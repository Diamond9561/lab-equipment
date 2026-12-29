package cn.lab;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

@TableName("app_user")
public class AppUser {
    @TableId(type=IdType.AUTO) public Long userId;
    public String userNo, fullName, userRole, gender;
    public Integer enabledFlag;
    @JsonIgnore public String passwordHash;
    public boolean admin(){return "管理员".equals(userRole);}
}
