package com.example.iotplatform.product.service;

import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.product.dto.ProductRequest;
import com.example.iotplatform.product.dto.ProductResponse;
import com.example.iotplatform.product.entity.Product;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.product.mapper.ProductMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductMapper productMapper;
    private final DeviceMapper deviceMapper;

    public ProductService(ProductMapper productMapper, DeviceMapper deviceMapper) {
        this.productMapper = productMapper;
        this.deviceMapper = deviceMapper;
    }

    public List<ProductResponse> listProducts() {
        return productMapper.selectList(null)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse createProduct(ProductRequest request) {
        LocalDateTime now = LocalDateTime.now();

        Product product = new Product();
        product.setId("P_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        product.setName(request.getName());
        product.setType(request.getType());
        product.setDescription(request.getDescription());
        product.setCreatedTime(now);
        product.setUpdatedTime(now);

        productMapper.insert(product);
        return toResponse(product);
    }

    public ProductResponse getProduct(String id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "product not found");
        }
        return toResponse(product);
    }

    public ProductResponse updateProduct(String id, ProductRequest request) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "product not found");
        }

        product.setName(request.getName());
        product.setType(request.getType());
        product.setDescription(request.getDescription());
        product.setUpdatedTime(LocalDateTime.now());

        productMapper.updateById(product);
        return toResponse(product);
    }

    public void deleteProduct(String id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "product not found");
        }

        long deviceCount = deviceMapper.countByProductId(id);
        if (deviceCount > 0) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "product has associated devices and cannot be deleted");
        }

        productMapper.deleteById(id);
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getType(),
                product.getDescription(),
                deviceMapper.countByProductId(product.getId()),
                product.getCreatedTime(),
                product.getUpdatedTime()
        );
    }
}
