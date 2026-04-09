package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("ax_shop")
public class AxShop {
    @TableId
    private String id;
    private String pid;
    private String merchantId;
    private String shopName;
    private String shopAddress;
    private String shopPhone;
    private String shopCover;
    private BigDecimal shopLatitude;
    private BigDecimal shopLongitude;
    private Integer shopOpen;
    private String shopDesc;
    private String shopTags;
    private BigDecimal shopRating;
    private Integer shopStatus;
    private Integer shopOrder;
    private Long shopAddTime;
    private Long shopEditTime;
}
