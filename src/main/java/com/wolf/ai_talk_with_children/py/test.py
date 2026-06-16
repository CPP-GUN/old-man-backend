import sys
import asyncio
import json
import queue
import threading
import base64
from collections import deque
from typing import Tuple, Optional

try:
    import pyaudio
    import websockets
    import numpy as np
except ImportError as e:
    print(
        f"缺少依赖: {e}\nWindows 上建议：\n  pip install pipwin; pipwin install pyaudio\n  pip install websockets numpy")
    sys.exit(1)

FORMAT = pyaudio.paInt16
CHANNELS = 1
RATE = 16000
CHUNK = 1024
WS_SERVER = "ws://localhost:8123/api/websocket"

# ============ VAD (语音活动检测) 参数 ============
# VAD_ENERGY_THRESHOLD: 音频能量阈值，低于此值认为是静音（推荐 300-500）
#   - 更低的值（如 300）：更敏感，容易检测微弱声音但可能误触发背景噪音
#   - 更高的值（如 500）：更迟钝，忽略低音量的说话
# VAD_SILENCE_DURATION: 检测到静音后的持续时长（秒），确认说话结束
#   - 更短的持续时间（如 0.3）：更快响应，但可能在短暂停顿时切断语句
#   - 更长的持续时间（如 0.8）：更容错但延迟更大
# VAD_PRE_SPEECH_BUFFER: 语音开始前需要包含的缓冲时长（秒），补偿反应延迟
#   - 增加此值可捕获语音开始前被漏掉的音频
VAD_ENERGY_THRESHOLD = 400
VAD_SILENCE_DURATION = 0.5  # 静音 0.5 秒后认为说话结束
VAD_PRE_SPEECH_BUFFER = 0.3  # 语音开始前包含 300ms 的缓冲


class VoiceActivityDetector:
    """
    语音活动检测器（VAD）：
    - 计算每个音频块的能量（RMS）
    - 使用能量阈值和状态机来检测语音开始与结束
    - 维护环形缓冲区以存储"语音前"的音频（用于补偿麦克风反应延迟）
    - 返回完整的语句：包括缓冲前的音频 + 整个语句 + 静音确认
    """

    def __init__(self, energy_threshold=VAD_ENERGY_THRESHOLD,
                 silence_duration=VAD_SILENCE_DURATION,
                 pre_speech_buffer_duration=VAD_PRE_SPEECH_BUFFER,
                 sample_rate=RATE, chunk_size=CHUNK):
        self.energy_threshold = energy_threshold
        self.silence_duration = silence_duration
        self.pre_speech_buffer_duration = pre_speech_buffer_duration
        self.sample_rate = sample_rate
        self.chunk_size = chunk_size

        # 状态：'silence'(等待语音), 'speech'(正在说话), 'post_speech'(语音结束，确认静音中)
        self.state = 'silence'

        # 用于计算缓冲区大小
        self.silence_frames_threshold = int(silence_duration * sample_rate / chunk_size)
        self.pre_speech_frames = int(pre_speech_buffer_duration * sample_rate / chunk_size)

        # 环形缓冲：存储最近的音频块，用于补偿"语音开始前"的音频
        self.circular_buffer = deque(maxlen=self.pre_speech_frames + 5)

        # 当前语句的音频块
        self.current_utterance = []

        # 静音计数器
        self.silence_counter = 0

    def calculate_energy(self, audio_chunk: bytes) -> float:
        """计算音频块的能量（RMS）"""
        # 将二进制数据转换为 int16 数组
        audio_data = np.frombuffer(audio_chunk, dtype=np.int16)
        # 计算 RMS（Root Mean Square）能量
        energy = np.sqrt(np.mean(audio_data.astype(np.float32) ** 2))
        return energy

    def process_chunk(self, audio_chunk: bytes) -> Tuple[bool, Optional[bytes]]:
        """
        处理一个音频块，返回 (是否完成语句, 完整语句字节数据或None)

        状态机：
        - silence: 等待能量 > threshold，转为 speech，同时获取缓冲区数据
        - speech: 累积音频，如果能量 < threshold，计数器+1，进入 post_speech
        - post_speech: 继续检查，若计数器达到阈值，则语句完成；否则返回 speech
        """
        self.circular_buffer.append(audio_chunk)
        energy = self.calculate_energy(audio_chunk)
        is_speech = energy > self.energy_threshold

        if self.state == 'silence':
            if is_speech:
                # 检测到语音开始
                self.state = 'speech'
                self.current_utterance = list(self.circular_buffer)  # 包含缓冲的音频
                self.silence_counter = 0
                print(f"[VAD] 检测到语音开始 (能量={energy:.1f})")
                return False, None

        elif self.state == 'speech':
            self.current_utterance.append(audio_chunk)
            if not is_speech:
                # 能量下降，可能是语音结束，进入确认阶段
                self.state = 'post_speech'
                self.silence_counter = 1
            else:
                self.silence_counter = 0

        elif self.state == 'post_speech':
            self.current_utterance.append(audio_chunk)
            if is_speech:
                # 又有声音，回到说话状态
                self.state = 'speech'
                self.silence_counter = 0
            else:
                self.silence_counter += 1
                if self.silence_counter >= self.silence_frames_threshold:
                    # 确认语音结束
                    utterance_data = b''.join(self.current_utterance)
                    print(f"[VAD] 检测到语音结束 (静音持续 {self.silence_counter} 块)")
                    # 重置状态
                    self.state = 'silence'
                    self.current_utterance = []
                    self.silence_counter = 0
                    return True, utterance_data

        return False, None


class AudioPlayer:
    """
    后台播放音频数据。
    注意：使用单例模式管理 PyAudio，避免资源泄漏。
    """
    _pa_instance = None  # 全局 PyAudio 实例

    def __init__(self):
        self.audio_queue = queue.Queue()
        self.playing = True
        # 使用单例模式管理 PyAudio，避免重复创建
        if AudioPlayer._pa_instance is None:
            AudioPlayer._pa_instance = pyaudio.PyAudio()
        self.pa = AudioPlayer._pa_instance
        self.stream = None
        self.thread = threading.Thread(target=self._play_audio, daemon=True)
        self.thread.start()

    def _play_audio(self):
        """后台线程中播放音频"""
        try:
            self.stream = self.pa.open(
                format=FORMAT,
                channels=CHANNELS,
                rate=RATE,
                output=True,
                frames_per_buffer=CHUNK
            )
            print("扬声器已就绪")

            while self.playing:
                try:
                    audio_data = self.audio_queue.get(timeout=1)
                    if audio_data is None:  # 停止信号
                        break
                    self.stream.write(audio_data)
                except queue.Empty:
                    continue
        except Exception as e:
            print(f"播放错误: {e}")
        finally:
            if self.stream:
                self.stream.stop_stream()
                self.stream.close()
            self.pa.terminate()

    def add_audio(self, data: bytes):
        """添加音频数据到队列"""
        self.audio_queue.put(data)

    def stop(self):
        """停止播放"""
        self.playing = False
        self.audio_queue.put(None)


async def record_and_send(server_uri: str = WS_SERVER) -> None:
    """
    主任务：建立 WebSocket 连接，启动录音和接收任务。
    使用共享的 PyAudio 实例避免资源泄漏。
    """
    # 重用全局 PyAudio 实例
    if AudioPlayer._pa_instance is None:
        AudioPlayer._pa_instance = pyaudio.PyAudio()
    pa = AudioPlayer._pa_instance
    stream = pa.open(format=FORMAT, channels=CHANNELS, rate=RATE, input=True, frames_per_buffer=CHUNK)

    try:
        async with websockets.connect(server_uri) as websocket:
            print(f"已连接到服务器: {server_uri}")
            print(f"开始持续录音，采样率={RATE}Hz，通道={CHANNELS}。按 Ctrl+C 停止。\n")

            # 发送配置信息（JSON格式）
            config = {
                "type": "config",
                "format": "int16",
                "channels": CHANNELS,
                "rate": RATE,
                "chunk_size": CHUNK
            }
            await websocket.send(json.dumps(config))

            # 创建音频播放器
            player = AudioPlayer()

            # 创建并发任务：发送和接收
            try:
                send_task = asyncio.create_task(send_audio(websocket, stream))
                receive_task = asyncio.create_task(receive_audio(websocket, player))

                # 等待两个任务中任一完成
                await asyncio.gather(send_task, receive_task)
            except KeyboardInterrupt:
                print("\n用户中断，正在停止...")
                send_task.cancel()
                receive_task.cancel()
                player.stop()
                try:
                    await asyncio.gather(send_task, receive_task)
                except asyncio.CancelledError:
                    pass
            finally:
                player.stop()
    except ConnectionRefusedError:
        print(f"错误: 无法连接到 {server_uri}。请确保后端服务器正在运行。")
        sys.exit(1)
    except websockets.WebSocketException as e:
        print(f"WebSocket 错误: {e}")
        sys.exit(1)
    finally:
        stream.stop_stream()
        stream.close()
        # 不调用 pa.terminate()，由程序退出时统一释放


async def send_audio(websocket, stream):
    """
    使用 VAD 的智能录音发送：
    - 持续从麦克风读取音频块
    - 每个音频块前先发送一条 JSON 消息，包含 type + endOfUtterance 标志
    - endOfUtterance == True 只在检测到一句话结束的最后一个音频块上置位
    """
    vad = VoiceActivityDetector()

    try:
        print("[VAD] 语音活动检测已启用，等待用户说话...")
        while True:
            # 从麦克风读取一个块
            data = stream.read(CHUNK, exception_on_overflow=False)

            # 使用 VAD 检测该块是否是某个语句的结尾
            is_complete, _ = vad.process_chunk(data)
            end_of_utterance = bool(is_complete)

            # 先发送一条 JSON 文本消息，告知后端该块是否为语句结束
            meta = {
                "type": "audio_chunk",
                "endOfUtterance": end_of_utterance,
            }
            try:
                await websocket.send(json.dumps(meta))
                # 再发送对应的音频二进制数据
                await websocket.send(data)
            except websockets.ConnectionClosed as e:
                print(f"[错误] 连接已关闭: {e}")
                raise

    except asyncio.CancelledError:
        print("\n[VAD] 发送已停止")
        raise




async def receive_audio(websocket, player):
    """
    接收来自后端的 AudioStreamMessage（JSON格式）并处理：
    - type == "AI_AUDIO"：解码 audioData 并播放；
    - type == "USER_TEXT" 或 "AI_TEXT"：打印文本内容（可选）；
    - type == "CONTROL"：处理控制命令（如 END_OF_UTTERANCE）。

    协议格式（JSON）：
    {
      "type": "AI_AUDIO",
      "audioData": "<base64编码的音频字节>",
      "text": null,
      "controlCode": null
    }
    """
    chunk_index = 0
    try:
        while True:
            message = await websocket.recv()

            # 后端发来的应该是 JSON 文本消息
            if isinstance(message, str):
                try:
                    obj = json.loads(message)
                    msg_type = obj.get("type", "")

                    if msg_type == "AI_AUDIO":
                        # 解码 base64 编码的音频数据并播放
                        audio_data_b64 = obj.get("audioData", "")
                        if audio_data_b64:
                            try:
                                audio_data = base64.b64decode(audio_data_b64)
                                player.add_audio(audio_data)
                                print(f"  [播放] AI_AUDIO 数据块 {chunk_index} ({len(audio_data)} 字节)")
                                chunk_index += 1
                            except Exception as e:
                                print(f"解码音频数据失败: {e}")

                    elif msg_type == "USER_TEXT":
                        # 用户识别到的文本（可选：显示为字幕）
                        text = obj.get("text", "")
                        print(f"  [用户文本] {text}")

                    elif msg_type == "AI_TEXT":
                        # AI 的文本回复（可选显示）
                        text = obj.get("text", "")
                        print(f"  [AI文本] {text}")

                    elif msg_type == "CONTROL":
                        # 控制事件（如句子结束、对话结束）
                        control_code = obj.get("controlCode", "")
                        print(f"  [控制] {control_code}")
                        # 如果是对话结束，可选：break 退出接收循环
                        if control_code == "END_OF_CONVERSATION":
                            print("  [控制] 对话结束，停止接收")
                            break

                except json.JSONDecodeError as e:
                    print(f"JSON 解析失败: {e}")

            elif isinstance(message, (bytes, bytearray)) and len(message) > 0:
                # 如果后端直接发送二进制数据（不包装在 JSON 里），也支持直接播放
                player.add_audio(bytes(message))
                print(f"  [播放] 二进制数据块 {chunk_index} ({len(message)} 字节)")
                chunk_index += 1

    except asyncio.CancelledError:
        print("接收已停止")
        raise
    except Exception as e:
        print(f"接收错误: {e}")


if __name__ == '__main__':
    try:
        asyncio.run(record_and_send())
    except KeyboardInterrupt:
        print("\n程序已停止")
        sys.exit(0)
    except Exception as e:
        print(f"\n致命错误: {e}")
        sys.exit(1)
    finally:
        # 清理 PyAudio 全局实例
        if AudioPlayer._pa_instance is not None:
            AudioPlayer._pa_instance.terminate()
            AudioPlayer._pa_instance = None