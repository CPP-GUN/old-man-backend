package com.wolf.ai_talk_with_children.service;

import com.mybatisflex.core.service.IService;
import com.wolf.ai_talk_with_children.pojo.dto.user.UserLoginDTO;
import com.wolf.ai_talk_with_children.pojo.entity.User;


public interface UserService extends IService<User> {

    User wxLogin(UserLoginDTO userLoginDTO);
}
