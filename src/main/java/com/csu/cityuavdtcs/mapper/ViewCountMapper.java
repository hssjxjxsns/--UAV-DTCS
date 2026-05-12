package com.csu.cityuavdtcs.mapper;

import com.csu.cityuavdtcs.entity.ViewCount;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Result;

@Mapper
public interface ViewCountMapper {

    @Select("SELECT id, total_views AS totalViews, daily_views AS dailyViews, view_date AS viewDate, " +
            "create_time AS createTime, update_time AS updateTime FROM view_count WHERE id = 1")
    @Results({
        @Result(property = "id", column = "id"),
        @Result(property = "totalViews", column = "totalViews"),
        @Result(property = "dailyViews", column = "dailyViews"),
        @Result(property = "viewDate", column = "viewDate"),
        @Result(property = "createTime", column = "createTime"),
        @Result(property = "updateTime", column = "updateTime")
    })
    ViewCount getCurrentViewCount();

    @Update("UPDATE view_count SET total_views = total_views + 1, daily_views = daily_views + 1 WHERE id = 1")
    void incrementViewCount();

    @Update("UPDATE view_count SET daily_views = 0 WHERE view_date < CURDATE()")
    void resetDailyViews();
}
