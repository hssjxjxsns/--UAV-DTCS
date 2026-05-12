package com.csu.cityuavdtcs.service;

import com.csu.cityuavdtcs.config.DemConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.util.HashMap;
import java.util.Map;

/**
 * DEM 高程数据服务
 * 支持 SRTM 格式的 .img 文件
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DemElevationService {
    
    private final DemConfig demConfig;
    
    private short[] elevationCache; // 内存缓存
    private boolean isLoaded = false;
    
    @PostConstruct
    public void init() {
        try {
            File file = new File(demConfig.getFilePath());
            if (!file.exists()) {
                // DEM 文件不存在，跳过加载
                isLoaded = false;
                return;
            }

            log.info("开始加载 DEM 文件: {}", demConfig.getFilePath());
            
            // 使用 NIO 读取文件
            try (RandomAccessFile raf = new RandomAccessFile(file, "r");
                 FileChannel channel = raf.getChannel()) {
                
                long fileSize = channel.size();
                log.info("DEM 文件大小: {} MB", fileSize / 1024 / 1024);
                
                // 分配缓冲区
                ByteBuffer buffer = ByteBuffer.allocateDirect((int) fileSize);
                buffer.order(ByteOrder.BIG_ENDIAN); // SRTM 是大端序
                
                // 读取数据
                channel.read(buffer);
                buffer.flip();
                
                // 解析高程数据
                int dataSize = buffer.capacity() / 2; // short 类型占2字节
                elevationCache = new short[dataSize];
                
                for (int i = 0; i < dataSize; i++) {
                    elevationCache[i] = buffer.getShort();
                }
                
                isLoaded = true;
                log.info("DEM 文件加载成功，数据点数: {}, 实际尺寸: {}x{}", 
                    dataSize, demConfig.getWidth(), demConfig.getHeight());
                
            }
            
        } catch (Exception e) {
            log.error("加载 DEM 文件失败", e);
            isLoaded = false;
        }
    }
    
    /**
     * 查询单点高程
     * @param lon 经度
     * @param lat 纬度
     * @return 高程（米），如果查询失败返回 0
     */
    public double getElevation(double lon, double lat) {
        if (!isLoaded) {
            log.warn("DEM 数据未加载，返回默认高程 0");
            return 0.0;
        }
        
        try {
            // 计算在 DEM 数据中的行列号
            // 经度从左到右，纬度从下到上
            double relativeLon = lon - demConfig.getStartLon();
            double relativeLat = lat - demConfig.getStartLat();
            
            // 计算行列索引
            int col = (int) (relativeLon / demConfig.getLonSpan() * demConfig.getWidth());
            int row = (int) (relativeLat / demConfig.getLatSpan() * demConfig.getHeight());
            
            // 纬度方向是从北到南，需要反转
            row = demConfig.getHeight() - 1 - row;
            
            // 边界检查
            if (col < 0 || col >= demConfig.getWidth() || row < 0 || row >= demConfig.getHeight()) {
                // 超出范围，返回默认高程
                log.debug("坐标超出 DEM 范围: lon={}, lat={}, col={}, row={}", lon, lat, col, row);
                return 0.0;
            }
            
            // 计算数组索引
            int index = row * demConfig.getWidth() + col;
            
            if (index < 0 || index >= elevationCache.length) {
                log.warn("索引超出范围: index={}, length={}", index, elevationCache.length);
                return 0.0;
            }
            
            short elevation = elevationCache[index];
            
            // SRTM 中 -32768 表示无效值（海洋、无数据区域）
            if (elevation == -32768) {
                return 0.0;
            }
            
            return elevation;
            
        } catch (Exception e) {
            log.error("查询高程失败: lon={}, lat={}", lon, lat, e);
            return 0.0;
        }
    }
    
    /**
     * 批量查询高程
     * @param coordinates 坐标列表，格式: {key: [lng, lat]}
     * @return 高程结果，格式: {key: elevation}
     */
    public Map<String, Double> getElevations(Map<String, double[]> coordinates) {
        Map<String, Double> results = new HashMap<>();
        
        coordinates.forEach((key, coord) -> {
            double elevation = getElevation(coord[0], coord[1]);
            results.put(key, elevation);
        });
        
        return results;
    }
    
    /**
     * 获取区域平均高程
     * @param minLon 最小经度
     * @param maxLon 最大经度
     * @param minLat 最小纬度
     * @param maxLat 最大纬度
     * @param sampleSize 采样点数
     * @return 平均高程
     */
    public double getAverageElevation(double minLon, double maxLon, double minLat, double maxLat, int sampleSize) {
        double total = 0.0;
        int count = 0;
        
        double lonStep = (maxLon - minLon) / sampleSize;
        double latStep = (maxLat - minLat) / sampleSize;
        
        for (int i = 0; i < sampleSize; i++) {
            for (int j = 0; j < sampleSize; j++) {
                double lon = minLon + i * lonStep;
                double lat = minLat + j * latStep;
                double elevation = getElevation(lon, lat);
                
                if (elevation > 0) {
                    total += elevation;
                    count++;
                }
            }
        }
        
        return count > 0 ? total / count : 0.0;
    }
    
    /**
     * 检查 DEM 是否已加载
     */
    public boolean isLoaded() {
        return isLoaded;
    }
}
