package cn.intgold.liborder.service;

import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.entity.AxUser;
import cn.intgold.liborder.mapper.AxUserMapper;
import cn.intgold.liborder.util.TimeUtil;
import cn.intgold.liborder.wx.WxMaClient;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PassportService {

    private final AxUserMapper userMapper;
    private final WxMaClient wxMaClient;

    public Map<String, Object> getMyDetail(String openId) {
        AxUser u = userMapper.selectOne(new LambdaQueryWrapper<AxUser>()
                .eq(AxUser::getPid, RequestContext.pid())
                .eq(AxUser::getUserMiniOpenid, openId));
        if (u == null) {
            return null;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("USER_MOBILE", u.getUserMobile());
        m.put("USER_NAME", u.getUserName());
        m.put("USER_CITY", u.getUserCity());
        m.put("USER_TRADE", u.getUserTrade());
        m.put("USER_WORK", u.getUserWork());
        return m;
    }

    public String getPhone(String code) {
        String phone = wxMaClient.getPhoneNumber(code);
        return phone != null ? phone : "";
    }

    public void editBase(String openId, Map<String, Object> input) {
        String pid = RequestContext.pid();
        String name = String.valueOf(input.get("name"));
        String mobile = String.valueOf(input.get("mobile"));
        String city = input.get("city") == null ? "" : String.valueOf(input.get("city"));
        String work = input.get("work") == null ? "" : String.valueOf(input.get("work"));
        String trade = input.get("trade") == null ? "" : String.valueOf(input.get("trade"));

        long cnt = userMapper.selectCount(new LambdaQueryWrapper<AxUser>()
                .eq(AxUser::getPid, pid)
                .eq(AxUser::getUserMiniOpenid, openId));
        if (cnt == 0) {
            AxUser u = new AxUser();
            String id = TimeUtil.makeId();
            u.setId(id);
            u.setPid(pid);
            u.setUserId(id);
            u.setUserMiniOpenid(openId);
            u.setUserName(name);
            u.setUserMobile(mobile);
            u.setUserCity(city);
            u.setUserWork(work);
            u.setUserTrade(trade);
            u.setUserStatus(1);
            u.setUserAddTime(TimeUtil.nowMs());
            u.setUserEditTime(TimeUtil.nowMs());
            userMapper.insert(u);
            return;
        }
        AxUser u = userMapper.selectOne(new LambdaQueryWrapper<AxUser>()
                .eq(AxUser::getPid, pid)
                .eq(AxUser::getUserMiniOpenid, openId));
        u.setUserName(name);
        u.setUserMobile(mobile);
        u.setUserCity(city);
        u.setUserWork(work);
        u.setUserTrade(trade);
        u.setUserEditTime(TimeUtil.nowMs());
        userMapper.updateById(u);
    }
}
