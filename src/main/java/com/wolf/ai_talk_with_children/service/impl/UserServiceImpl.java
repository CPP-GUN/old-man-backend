package com.wolf.ai_talk_with_children.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.wolf.ai_talk_with_children.exception.BusinessException;
import com.wolf.ai_talk_with_children.exception.ErrorCode;
import com.wolf.ai_talk_with_children.mapper.UserMapper;
import com.wolf.ai_talk_with_children.pojo.dto.user.UserLoginDTO;
import com.wolf.ai_talk_with_children.pojo.entity.User;
import com.wolf.ai_talk_with_children.properties.WeChatProperties;
import com.wolf.ai_talk_with_children.service.UserService;
import com.wolf.ai_talk_with_children.utils.HttpClientUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    //微信接口服务地址
    public static final String WX_LOGIN = "https://api.weixin.qq.com/sns/jscode2session";

    @Autowired
    private WeChatProperties weChatProperties;


    @Override
    public User wxLogin(UserLoginDTO userLoginDTO) {
        String openid = getOpenid(userLoginDTO.getCode());

        //如果openid为空，抛异常
        if (openid == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        //判断是不是新用户，如果是新用户，自动完成注册
        User user = getOne(new QueryWrapper().eq(User::getOpenid, openid));

        if (user == null){
            user = User.builder()
                    .openid(openid)
                    .id(1L)
                    .build();
            save(user);
        }

        return user;
    }

    private String getOpenid(String code) {
        //调用微信接口，获取openid
        HashMap<String, String> map = new HashMap<>();
        map.put("appid", weChatProperties.getAppid());
        map.put("secret", weChatProperties.getSecret());
        map.put("js_code", code);
        map.put("grant_type", "authorization_code");
        String json = HttpClientUtil.doGet(WX_LOGIN, map);
        JSONObject jsonObject = JSON.parseObject(json);
        String openid = jsonObject.getString("openid");
        return openid;
    }
}
