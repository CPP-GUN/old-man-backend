package com.wolf.ai_talk_with_children.interceptor;

import com.wolf.ai_talk_with_children.utils.JwtUtils;
import com.wolf.ai_talk_with_children.utils.ThreadLocalUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

import static com.wolf.ai_talk_with_children.constant.JwtClaimsConstant.USER_ID;

@Slf4j
@Component
public class LoginInterceptor implements HandlerInterceptor {


    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)throws Exception{

        String requestURI = request.getRequestURI();

        //2、获取请求头token
        String token = request.getHeader("authorization");
        log.info(token);

        try {
            Map<String ,Object> claims = JwtUtils.parseToken(token);
            //用TreadLocal保存用户信息，方便下级controller层获取用户信息
            ThreadLocalUtil.set(claims.get(USER_ID));
            return true;
        } catch (Exception e) {
            response.setStatus(401);
            return false;
        }


    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        //移除线程变量中的数据
        ThreadLocalUtil.remove();
    }
}
