package com.mcsp.truematch.ui;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class RegistrationData implements Serializable {
    // ThisIsMeActivity
    public String firstName;
    public String lastName;
    public Date   birthDate;   // 在 ThisIsMeActivity 中解析成 Date 并赋值

    // GenderActivity
    public String gender;      // "Male" / "Female" / "Others" / null

    // PhotoActivity
    public String photoUri;    // 选图时的 content Uri 字符串，可为 null

    // LanguageActivity
    public List<String> languages = new ArrayList<>(); // 支持多个语言，可空

    // TagsActivity
    public String tags; // 可空，自我描述/兴趣

    // RegisterFinalActivity
    public String email;       // Email 登录
    public String password;    // 登录密码
}
