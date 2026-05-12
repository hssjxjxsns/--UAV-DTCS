package com.csu.cityuavdtcs.task;

import com.csu.cityuavdtcs.mapper.SysUserMapper;
import com.csu.cityuavdtcs.mapper.UavAircraftMapper;
import com.csu.cityuavdtcs.entity.SysUser;
import com.csu.cityuavdtcs.entity.UavAircraft;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 禁飞时间清理定时任务
 * 定期检查并清理已过期的禁飞时间
 */
@Component
public class NoFlyTimeCleanupTask {

    private static final Logger logger = LoggerFactory.getLogger(NoFlyTimeCleanupTask.class);

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private UavAircraftMapper aircraftMapper;

    /**
     * 每小时执行一次，清理已过期的禁飞时间
     * 检查用户的no_fly_until字段，如果已过期，则设置为null
     */
    @Scheduled(cron = "0 0 * * * ?") // 每小时的第0分钟执行
    public void cleanupExpiredNoFlyTime() {
        try {
            logger.info("开始清理已过期的禁飞时间...");
            LocalDateTime now = LocalDateTime.now();
            int userCount = 0;
            int aircraftCount = 0;

            // 查询所有有禁飞时间的用户
            List<SysUser> users = sysUserMapper.selectList(new SysUser());
            for (SysUser user : users) {
                if (user.getNoFlyUntil() != null && user.getNoFlyUntil().isBefore(now)) {
                    user.setNoFlyUntil(null);
                    sysUserMapper.updateById(user);
                    userCount++;
                    logger.info("用户[{}]的禁飞时间已过期，已清除禁飞状态", user.getUsername());
                }
            }

            // 查询所有有禁飞时间的飞行器
            List<UavAircraft> aircrafts = aircraftMapper.selectList(new UavAircraft());
            for (UavAircraft aircraft : aircrafts) {
                if (aircraft.getNoFlyUntil() != null && aircraft.getNoFlyUntil().isBefore(now)) {
                    aircraftMapper.updateNoFlyUntil(aircraft.getId(), null);
                    aircraftCount++;
                    logger.info("飞行器[{}]的禁飞时间已过期，已清除禁飞状态", aircraft.getAircraftNo());
                }
            }

            logger.info("禁飞时间清理完成：清除用户{}个，飞行器{}个", userCount, aircraftCount);
        } catch (Exception e) {
            logger.error("清理已过期的禁飞时间时发生错误", e);
        }
    }
}
