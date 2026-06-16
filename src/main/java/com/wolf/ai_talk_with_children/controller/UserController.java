package com.wolf.ai_talk_with_children.controller;

import cn.hutool.core.bean.BeanUtil;
import com.wolf.ai_talk_with_children.common.BaseResponse;
import com.wolf.ai_talk_with_children.common.ResultUtils;
import com.wolf.ai_talk_with_children.constant.JwtClaimsConstant;
import com.wolf.ai_talk_with_children.pojo.dto.user.UserDto;
import com.wolf.ai_talk_with_children.pojo.dto.user.UserLoginDTO;
import com.wolf.ai_talk_with_children.pojo.entity.User;
import com.wolf.ai_talk_with_children.pojo.vo.UserLoginVO;
import com.wolf.ai_talk_with_children.pojo.vo.UserVo;
import com.wolf.ai_talk_with_children.properties.JwtProperties;
import com.wolf.ai_talk_with_children.service.UserService;
import com.wolf.ai_talk_with_children.utils.JwtUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/user")
@Slf4j
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtProperties jwtProperties;


    @PostMapping("/login")
    public BaseResponse<UserLoginVO> login(@RequestBody UserLoginDTO loginDTO) {
        log.info("微信用户登录：{}", loginDTO);
        User user= userService.wxLogin(loginDTO);

        //生成jwt令牌
        Map<String, Object> claims = new HashMap<>();
        claims.put(JwtClaimsConstant.USER_ID, user.getId());
        String token = JwtUtils.generateToken(claims);
        UserLoginVO userLoginVO = UserLoginVO.builder()
                .openid(user.getOpenid())
                .token(token)
                .build();

        return ResultUtils.success(userLoginVO);
    }

    @GetMapping("/info")
    public BaseResponse<UserVo> info(){
        return ResultUtils.success(BeanUtil.copyProperties(userService.getById(1L), UserVo.class));
    }

    @PutMapping("/update")
    public BaseResponse<Boolean> update(@RequestBody UserDto userDto){
        User user = userService.getById(1L);
        if (!userDto.getUsername().isBlank()){
            user.setUsername(userDto.getUsername());
        }
        if (!userDto.getPhone().isBlank()){
            user.setPhone(userDto.getPhone());
        }
        if (!userDto.getOldmanName().isBlank()){
            user.setOldmanName(userDto.getOldmanName());
        }
        if (!userDto.getChildIdCard().isBlank()){
            user.setChildIdCard(userDto.getChildIdCard());
        }
        if (userDto.getElderlyAge() != null){
            user.setElderlyAge(userDto.getElderlyAge());
        }
        if (userDto.getElderlyHeight() != null){
            user.setElderlyHeight(userDto.getElderlyHeight());
        }
        if (userDto.getElderlyWeight() != null){
            user.setElderlyWeight(userDto.getElderlyWeight());
        }
        if (!userDto.getElderlyIdCard().isBlank()){
            user.setElderlyIdCard(userDto.getElderlyIdCard());
        }
        if (!userDto.getElderlyAddress().isBlank()){
            user.setElderlyAddress(userDto.getElderlyAddress());
        }
        return ResultUtils.success(userService.updateById(user));
    }
}
