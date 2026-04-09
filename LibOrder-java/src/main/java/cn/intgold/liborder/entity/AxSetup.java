package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_setup")
public class AxSetup {
    @TableId
    private String id;
    private String pid;
    private String setupId;
    private String setupName;
    private String setupAbout;
    private String setupAboutPic;
    private String setupServicePic;
    private String setupOfficePic;
    private String setupAddress;
    private String setupPhone;
    private Long setupAddTime;
    private Long setupEditTime;
    private String setupAddIp;
    private String setupEditIp;
}
