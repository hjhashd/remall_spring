package com.remall.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class UserProfileDTO {
    private String nickname;
    private String bio;
    private Integer gender;
    private LocalDate birthday;
}
