package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_merchant")
public class AxMerchant {
    @TableId
    private String id;
    private String merchantName;
    private String merchantAccount;
    private String merchantPassword;
    private String merchantContact;
    private String merchantPhone;
    private String merchantRemark;
    /** 1=正常, 0=冻结 */
    private Integer merchantStatus;
    /** 是否首次登录需要改密: 1=是 */
    private Integer mustChangePwd;
    private Long merchantAddTime;
    private Long merchantEditTime;
}
