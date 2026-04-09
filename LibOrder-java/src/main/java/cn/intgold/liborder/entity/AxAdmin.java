package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_admin")
public class AxAdmin {
    @TableId
    private String id;
    private String pid;
    private String adminId;
    private String adminName;
    private String adminPhone;
    private Integer adminStatus;
    private Integer adminLoginCnt;
    private Long adminLoginTime;
    private Integer adminType;
    private String adminToken;
    private Long adminTokenTime;
    private Long adminAddTime;
    private Long adminEditTime;
    private String adminAddIp;
    private String adminEditIp;
}
