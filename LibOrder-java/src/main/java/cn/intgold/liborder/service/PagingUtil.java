package cn.intgold.liborder.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class PagingUtil {

    private PagingUtil() {}

    public static <T> Map<String, Object> query(
            BaseMapper<T> mapper,
            Supplier<QueryWrapper<T>> wrapperSupplier,
            int page,
            int size,
            boolean isTotal,
            int oldTotal) {

        if (size <= 0 || size > 1000) {
            size = 20;
        }
        long total = 0;
        if (isTotal) {
            QueryWrapper<T> cw = wrapperSupplier.get();
            Long c = mapper.selectCount(cw);
            total = c == null ? 0 : c;
        }

        long offset = (long) (page - 1) * size;
        if (page > 1 && oldTotal > 0 && isTotal) {
            long extra = total - oldTotal;
            if (extra > 0) {
                offset += extra;
            }
        }

        QueryWrapper<T> lw = wrapperSupplier.get();
        lw.last("LIMIT " + offset + "," + size);
        List<T> list = mapper.selectList(lw);

        Map<String, Object> ret = new HashMap<>();
        ret.put("page", page);
        ret.put("size", size);
        ret.put("list", list);
        if (isTotal) {
            ret.put("total", total);
            ret.put("count", (int) Math.ceil(total / (double) size));
        }
        return ret;
    }

    public static String like(String q) {
        if (StringUtils.isBlank(q)) {
            return null;
        }
        return "%" + q.replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
