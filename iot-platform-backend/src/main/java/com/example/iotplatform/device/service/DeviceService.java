package com.example.iotplatform.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.dto.DeviceCreateRequest;
import com.example.iotplatform.device.dto.DeviceDetailResponse;
import com.example.iotplatform.device.dto.DeviceResponse;
import com.example.iotplatform.device.dto.DeviceUpdateRequest;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.entity.DeviceShadow;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.device.mapper.DeviceShadowMapper;
import com.example.iotplatform.device.support.DeviceShadowDefaults;
import com.example.iotplatform.product.entity.Product;
import com.example.iotplatform.product.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DeviceService {

    private final DeviceMapper deviceMapper;
    private final DeviceShadowMapper deviceShadowMapper;
    private final ProductMapper productMapper;

    private final SecureRandom secureRandom = new SecureRandom();

    public DeviceService(DeviceMapper deviceMapper,
                         DeviceShadowMapper deviceShadowMapper,
                         ProductMapper productMapper) {
        this.deviceMapper = deviceMapper;
        this.deviceShadowMapper = deviceShadowMapper;
        this.productMapper = productMapper;
    }

    public List<DeviceResponse> listDevices(String productId) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(productId)) {
            wrapper.eq(Device::getProductId, productId);
        }

        List<Device> devices = deviceMapper.selectList(wrapper);
        Map<String, Product> productMap = loadProductMap(devices);

        return devices.stream()
                .map(device -> toResponse(device, productMap.get(device.getProductId())))
                .toList();
    }

    @Transactional
    public DeviceDetailResponse createDevice(DeviceCreateRequest request) {
        Product product = productMapper.selectById(request.getProductId());
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "product not found");
        }

        Long sameNodeCount = deviceMapper.selectCount(new LambdaQueryWrapper<Device>()
                .eq(Device::getNodeId, request.getNodeId()));
        if (sameNodeCount > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "nodeId already exists");
        }

        LocalDateTime now = LocalDateTime.now();

        Device device = new Device();
        device.setDeviceId("DVC_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        device.setProductId(request.getProductId());
        device.setNodeId(request.getNodeId());
        device.setDeviceName(request.getDeviceName());
        device.setLocation(normalizeLocation(request.getLocation()));
        device.setSecret(generateSecret());
        device.setStatus("offline");
        device.setLastOnlineTime(null);
        device.setActivatedTime(null);
        device.setCreatedTime(now);
        device.setUpdatedTime(now);

        deviceMapper.insert(device);

        DeviceShadow shadow = new DeviceShadow();
        shadow.setDeviceId(device.getDeviceId());
        shadow.setShadowData(DeviceShadowDefaults.INITIAL_SHADOW_DATA);
        shadow.setVersion(DeviceShadowDefaults.INITIAL_VERSION);
        shadow.setUpdatedTime(now);

        deviceShadowMapper.insert(shadow);

        return toDetailResponse(device, product);
    }

    public DeviceDetailResponse getDevice(String deviceId) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device not found");
        }
        return toDetailResponse(device, productMapper.selectById(device.getProductId()));
    }

    public DeviceDetailResponse updateDevice(String deviceId, DeviceUpdateRequest request) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device not found");
        }

        device.setDeviceName(request.getDeviceName());
        device.setLocation(normalizeLocation(request.getLocation()));
        device.setUpdatedTime(LocalDateTime.now());
        deviceMapper.updateById(device);

        return toDetailResponse(device, productMapper.selectById(device.getProductId()));
    }

    /**
     * Deletes shadow and device in one transaction. Telemetry, logs, and alerts still rely on DB ON DELETE CASCADE.
     */
    @Transactional
    public void deleteDevice(String deviceId) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device not found");
        }
        deviceShadowMapper.deleteById(deviceId);
        deviceMapper.deleteById(deviceId);
    }

    private Map<String, Product> loadProductMap(List<Device> devices) {
        List<String> productIds = devices.stream()
                .map(Device::getProductId)
                .distinct()
                .toList();
        if (productIds.isEmpty()) {
            return Map.of();
        }
        return productMapper.selectBatchIds(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
    }

    private String generateSecret() {
        byte[] bytes = new byte[16];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private DeviceResponse toResponse(Device device, Product product) {
        return new DeviceResponse(
                device.getDeviceId(),
                device.getProductId(),
                productName(product),
                productType(product),
                device.getNodeId(),
                device.getDeviceName(),
                device.getLocation(),
                device.getStatus(),
                device.getLastOnlineTime(),
                device.getActivatedTime(),
                device.getCreatedTime(),
                device.getUpdatedTime()
        );
    }

    private DeviceDetailResponse toDetailResponse(Device device, Product product) {
        return new DeviceDetailResponse(
                device.getDeviceId(),
                device.getProductId(),
                productName(product),
                productType(product),
                device.getNodeId(),
                device.getDeviceName(),
                device.getLocation(),
                device.getSecret(),
                device.getStatus(),
                device.getLastOnlineTime(),
                device.getActivatedTime(),
                device.getCreatedTime(),
                device.getUpdatedTime()
        );
    }

    private String productName(Product product) {
        return product != null ? product.getName() : "";
    }

    private String productType(Product product) {
        return product != null ? product.getType() : "";
    }

    private String normalizeLocation(String location) {
        return StringUtils.hasText(location) ? location.trim() : null;
    }
}
