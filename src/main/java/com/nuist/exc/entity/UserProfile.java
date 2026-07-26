package com.nuist.exc.entity;

import lombok.Data;

@Data
public class UserProfile {
    Long id;
    Long userId;
    String phone;
    String address;
    String avatar;
    String bio;

}
