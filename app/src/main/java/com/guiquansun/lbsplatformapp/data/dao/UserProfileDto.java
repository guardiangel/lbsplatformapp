package com.guiquansun.lbsplatformapp.data.dao;

/**
 * 个人用户资料，保存到Google Firebase，不映射room数据库
 */
public class UserProfileDto {
    public String uid;//userid
    public String nickname;//别名
    public String phone;//电话
    public String homeAddress;//家庭住址
    public String workAddress;//工作地址
    public String languagePref;//语言偏好
    public Double homeLat;//家庭纬度
    public Double homeLng;//家庭经度
    public Double workLat;//工作地址纬度
    public Double workLng;//工作地址经度

    public UserProfileDto() {} //Firestore反序列化需要空构造

    public UserProfileDto(String uid, String nickname, String phone,
                          String homeAddress, String workAddress, String languagePref,
                          Double homeLat, Double homeLng, Double workLat, Double workLng) {
        this.uid = uid;
        this.nickname = nickname;
        this.phone = phone;
        this.homeAddress = homeAddress;
        this.workAddress = workAddress;
        this.languagePref = languagePref;
        this.homeLat = homeLat;
        this.homeLng = homeLng;
        this.workLat = workLat;
        this.workLng = workLng;
    }
}

