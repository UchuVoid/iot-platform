package com.example.iotplatform.product.service;

import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.product.dto.ProductRequest;
import com.example.iotplatform.product.dto.ProductResponse;
import com.example.iotplatform.product.entity.Product;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.product.mapper.ProductMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductMapper productMapper;

    @Mock
    private DeviceMapper deviceMapper;

    @InjectMocks
    private ProductService productService;

    @Test
    void createProductGeneratesPrefixedId() {
        ProductRequest request = new ProductRequest();
        request.setName("烟雾报警器");
        request.setType("sensor");
        request.setDescription("用于烟雾浓度采集");

        when(productMapper.insert(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setCreatedTime(LocalDateTime.now());
            product.setUpdatedTime(LocalDateTime.now());
            return 1;
        });
        when(deviceMapper.countByProductId(any())).thenReturn(0L);

        ProductResponse response = productService.createProduct(request);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productMapper).insert(captor.capture());

        assertThat(captor.getValue().getId()).startsWith("P_");
        assertThat(response.getId()).startsWith("P_");
        assertThat(response.getName()).isEqualTo("烟雾报警器");
        assertThat(response.getType()).isEqualTo("sensor");
        assertThat(response.getDeviceCount()).isZero();
    }

    @Test
    void getProductThrowsNotFoundWhenMissing() {
        when(productMapper.selectById("missing")).thenReturn(null);

        assertThatThrownBy(() -> productService.getProduct("missing"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                    assertThat(businessException.getMessage()).isEqualTo("product not found");
                });
    }

    @Test
    void updateProductUpdatesFields() {
        Product existing = new Product();
        existing.setId("P_TEMP_SENSOR");
        existing.setName("旧名称");
        existing.setType("sensor");
        existing.setDescription("旧说明");
        existing.setCreatedTime(LocalDateTime.now().minusDays(1));
        existing.setUpdatedTime(LocalDateTime.now().minusDays(1));

        ProductRequest request = new ProductRequest();
        request.setName("温湿度传感器");
        request.setType("sensor");
        request.setDescription("新说明");

        when(productMapper.selectById("P_TEMP_SENSOR")).thenReturn(existing);
        when(productMapper.updateById(any(Product.class))).thenReturn(1);
        when(deviceMapper.countByProductId("P_TEMP_SENSOR")).thenReturn(0L);

        ProductResponse response = productService.updateProduct("P_TEMP_SENSOR", request);

        assertThat(response.getName()).isEqualTo("温湿度传感器");
        assertThat(response.getDescription()).isEqualTo("新说明");
        assertThat(existing.getName()).isEqualTo("温湿度传感器");
        assertThat(existing.getType()).isEqualTo("sensor");
    }

    @Test
    void deleteProductThrowsNotFoundWhenMissing() {
        when(productMapper.selectById("missing")).thenReturn(null);

        assertThatThrownBy(() -> productService.deleteProduct("missing"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                });
    }

    @Test
    void deleteProductThrowsConflictWhenDevicesExist() {
        Product product = new Product();
        product.setId("P_TEMP_SENSOR");

        when(productMapper.selectById("P_TEMP_SENSOR")).thenReturn(product);
        when(deviceMapper.countByProductId("P_TEMP_SENSOR")).thenReturn(2L);

        assertThatThrownBy(() -> productService.deleteProduct("P_TEMP_SENSOR"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
                    assertThat(businessException.getMessage())
                            .isEqualTo("product has associated devices and cannot be deleted");
                });
    }

    @Test
    void listProductsReturnsDeviceCount() {
        Product product = new Product();
        product.setId("P_TEMP_SENSOR");
        product.setName("温湿度传感器");
        product.setType("sensor");
        product.setCreatedTime(LocalDateTime.now());
        product.setUpdatedTime(LocalDateTime.now());

        when(productMapper.selectList(null)).thenReturn(List.of(product));
        when(deviceMapper.countByProductId("P_TEMP_SENSOR")).thenReturn(3L);

        List<ProductResponse> responses = productService.listProducts();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getId()).isEqualTo("P_TEMP_SENSOR");
        assertThat(responses.get(0).getDeviceCount()).isEqualTo(3L);
    }
}
