package com.sk.demo.domain;

import lombok.Data;

import jakarta.persistence.*;

/**
 * @Title: User
 * @Package: com.sk.demo.domain
 * @Description:
 * @Author: sunkuan
 * @Date: 2020/6/23 - 14:07
 */
@Data
@Entity
//@Table(name = "user1")
public class User {
    @Id
    @GeneratedValue
//    @Column(name = "id")
    private Integer id;

    //    @Column(name = "name")
    private String name;

    @lombok.ToString.Exclude
    private String password;
}
