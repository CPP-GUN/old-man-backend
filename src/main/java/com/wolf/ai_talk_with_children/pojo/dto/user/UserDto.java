package com.wolf.ai_talk_with_children.pojo.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDto {

    /**
     * 用户名
     */
    private String username;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 关联老人姓名
     */
    private String oldmanName;


    /**
     * 子女身份证号
     */
    private String childIdCard;

    /**
     * 老人年龄
     */
    private Integer elderlyAge;

    /**
     * 老人身高(单位：cm)
     */
    private BigDecimal elderlyHeight;

    /**
     * 老人体重(单位：kg)
     */
    private BigDecimal elderlyWeight;

    /**
     * 老人身份证号
     */
    private String elderlyIdCard;

    /**
     * 老人住址
     */
    private String elderlyAddress;

}
