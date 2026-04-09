package cn.intgold.liborder.service;

import cn.intgold.liborder.common.RequestContext;
import cn.intgold.liborder.entity.AxSetup;
import cn.intgold.liborder.mapper.AxSetupMapper;
import cn.intgold.liborder.util.JsonUtil;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class HomeService {

    private final AxSetupMapper setupMapper;

    public Map<String, Object> getSetupAll() {
        String pid = RequestContext.pid();
        AxSetup s = setupMapper.selectOne(new LambdaQueryWrapper<AxSetup>().eq(AxSetup::getPid, pid));
        if (s == null) {
            String id = TimeUtil.makeId();
            s = new AxSetup();
            s.setId(id);
            s.setPid(pid);
            s.setSetupId(id);
            s.setSetupAbout("关于我们");
            s.setSetupAddTime(TimeUtil.nowMs());
            s.setSetupEditTime(TimeUtil.nowMs());
            setupMapper.insert(s);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("_id", s.getId());
        m.put("SETUP_ABOUT", s.getSetupAbout());
        m.put("SETUP_ABOUT_PIC", JsonUtil.parseList(s.getSetupAboutPic()));
        m.put("SETUP_ADDRESS", s.getSetupAddress());
        m.put("SETUP_OFFICE_PIC", JsonUtil.parseList(s.getSetupOfficePic()));
        m.put("SETUP_PHONE", s.getSetupPhone());
        m.put("SETUP_SERVICE_PIC", JsonUtil.parseList(s.getSetupServicePic()));
        return m;
    }
}
