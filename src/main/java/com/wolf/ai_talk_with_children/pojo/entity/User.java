package com.wolf.ai_talk_with_children.pojo.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.sql.Timestamp;

import java.io.Serial;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 *  实体类。
 *
 * @author <a href="#">wolf</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("user")
public class User implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 第三方唯一标识
     */
    private String openid;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 关联老人姓名
     */
    private String oldmanName;

    /**
     * 创建时间
     */
    private Timestamp createTime;

    /**
     * 更新时间
     */
    private Timestamp updateTime;

    /**
     * 软删除标记
     */
    @Column(isLogicDelete = true)
    private Integer isDeleted;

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
