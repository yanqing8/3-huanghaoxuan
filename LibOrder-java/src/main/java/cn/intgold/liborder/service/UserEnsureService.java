package cn.intgold.liborder.service;

import cn.intgold.liborder.config.AppProperties;
import cn.intgold.liborder.entity.AxUser;
import cn.intgold.liborder.mapper.AxUserMapper;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserEnsureService {

    private final AxUserMapper userMapper;
    private final AppProperties appProperties;

    /**
     * 首次：按 openid 注册；已存在：更新登录次数与时间（静默登录）
     */
    public void ensureWxUser(String openId) {
        if (openId == null || openId.isBlank()) {
            return;
        }
        String pid = appProperties.getDefaultPid();
        AxUser u = userMapper.selectOne(new LambdaQueryWrapper<AxUser>()
                .eq(AxUser::getPid, pid)
                .eq(AxUser::getUserMiniOpenid, openId));
        long now = TimeUtil.nowMs();
        if (u == null) {
            String id = TimeUtil.makeId();
            AxUser n = new AxUser();
            n.setId(id);
            n.setPid(pid);
            n.setUserId(id);
            n.setUserMiniOpenid(openId);
            n.setUserStatus(1);
            n.setUserLoginCnt(1);
            n.setUserLoginTime(now);
            n.setUserAddTime(now);
            n.setUserEditTime(now);
            userMapper.insert(n);
        } else {
            int cnt = u.getUserLoginCnt() == null ? 0 : u.getUserLoginCnt();
            u.setUserLoginCnt(cnt + 1);
            u.setUserLoginTime(now);
            u.setUserEditTime(now);
            userMapper.updateById(u);
        }
    }
}
