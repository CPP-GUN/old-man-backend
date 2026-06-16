package com.wolf.ai_talk_with_children.job;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.wolf.ai_talk_with_children.pojo.dto.mood.EmotionRatioDto;
import com.wolf.ai_talk_with_children.pojo.entity.EmotionRatio;
import com.wolf.ai_talk_with_children.service.EmotionRatioService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmotionRatioScheduler {

    private final EmotionRatioService emotionRatioService;

    // 每小时10分执行（如00:10、01:10、02:10...）
    @Scheduled(cron = "0 10 * * * ?")
    public void scanDueEmotionRatios() {
        OkHttpClient client = new OkHttpClient();

        Request request = new Request.Builder()
                .url("https://rlqxsb.model.startalks.net/emotion/agg/simple")
                .addHeader("Accept", "application/json, text/plain, */*")
                .build();
        // 3. 发送请求并处理响应
        try (Response response = client.newCall(request).execute()) {
            // 先判断请求是否成功（HTTP状态码200-299）
            if (!response.isSuccessful()) {
                throw new IOException("请求失败，状态码：" + response.code() + " " + response.message());
            }

            // 4. 读取响应体内容（核心：这才是浏览器里看到的内容）
            String responseBody = response.body().string();
            log.info("接口响应状态：" + response.code() + " " + response.message());
            log.info("接口返回内容：" + responseBody); // 这里能看到message字段

            JSONObject entries = JSONUtil.parseObj(responseBody);
            EmotionRatioDto emotionRatioDto = JSONUtil.toBean(entries, EmotionRatioDto.class);

            log.info(emotionRatioDto.toString());

            EmotionRatio emotionRatio = new EmotionRatio();
            BeanUtil.copyProperties(emotionRatioDto, emotionRatio);

            emotionRatio.setTimeDimension(0);
            emotionRatioService.save(emotionRatio);
        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("请求接口失败：" + e.getMessage(), e);
        }
    }

    // 每天0点10分执行
    @Scheduled(cron = "0 10 0 * * ?")
    public void statisticsDaily() {
        // 1. 固定统计时间范围，避免多次调用 LocalDateTime.now()
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusDays(1);

        // 2. 查询近1天内的所有 EmotionRatio 记录
        List<EmotionRatio> allList = emotionRatioService.list(new QueryWrapper()
                .ge(EmotionRatio::getCreateTime, startTime)
                .le(EmotionRatio::getCreateTime, endTime));

        if (allList.isEmpty()) {
            log.info("[EmotionRatioScheduler] 近1天内没有需要统计的情绪比例数据");
            return;
        }

        // 3. 按 userId 分组，转换成 Map（key=userId，value=该用户的所有 EmotionRatio 记录）
        Map<Long, List<EmotionRatio>> userIdToEmotionListMap = allList.stream()
                .collect(Collectors.groupingBy(EmotionRatio::getUserId));

        // 4. 遍历所有用户的分组数据
        userIdToEmotionListMap.forEach((userId, records) -> {
            if (records == null || records.isEmpty()) {
                return;
            }

            int count = records.size();
            BigDecimal divisor = BigDecimal.valueOf(count);

            BigDecimal angryRatio = BigDecimal.ZERO;
            BigDecimal disgustRatio = BigDecimal.ZERO;
            BigDecimal fearRatio = BigDecimal.ZERO;
            BigDecimal happyRatio = BigDecimal.ZERO;
            BigDecimal neutralRatio = BigDecimal.ZERO;
            BigDecimal sadRatio = BigDecimal.ZERO;
            BigDecimal surpriseRatio = BigDecimal.ZERO;

            // 累加每条记录的情绪占比
            for (EmotionRatio ratio : records) {
                angryRatio = angryRatio.add(ratio.getAngryRatio());
                disgustRatio = disgustRatio.add(ratio.getDisgustRatio());
                fearRatio = fearRatio.add(ratio.getFearRatio());
                happyRatio = happyRatio.add(ratio.getHappyRatio());
                neutralRatio = neutralRatio.add(ratio.getNeutralRatio());
                sadRatio = sadRatio.add(ratio.getSadRatio());
                surpriseRatio = surpriseRatio.add(ratio.getSurpriseRatio());
            }

            EmotionRatio emotionRatio = new EmotionRatio();
            emotionRatio.setUserId(userId);
            emotionRatio.setTimeDimension(1);

            // 这里保留 4 位小数，四舍五入，你可以按需要调整
            emotionRatio.setAngryRatio(angryRatio.divide(divisor, 4, RoundingMode.HALF_UP));
            emotionRatio.setDisgustRatio(disgustRatio.divide(divisor, 4, RoundingMode.HALF_UP));
            emotionRatio.setFearRatio(fearRatio.divide(divisor, 4, RoundingMode.HALF_UP));
            emotionRatio.setHappyRatio(happyRatio.divide(divisor, 4, RoundingMode.HALF_UP));
            emotionRatio.setNeutralRatio(neutralRatio.divide(divisor, 4, RoundingMode.HALF_UP));
            emotionRatio.setSadRatio(sadRatio.divide(divisor, 4, RoundingMode.HALF_UP));
            emotionRatio.setSurpriseRatio(surpriseRatio.divide(divisor, 4, RoundingMode.HALF_UP));

            emotionRatioService.save(emotionRatio);
        });
    }
}
