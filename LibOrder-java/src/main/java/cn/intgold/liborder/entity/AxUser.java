package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_user")
public class AxUser {
    @TableId
    private String id;
    private String pid;
    private String userId;
    private String userMiniOpenid;
    private Integer userStatus;
    private String userName;
    private String userMobile;
    private String userWork;
    private String userCity;
    private String userTrade;
    private Integer userLoginCnt;
    private Long userLoginTime;
    private Long userAddTime;
    private String userAddIp;
    private Long userEditTime;
    private String userEditIp;
}
