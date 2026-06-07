package cn.lingnan.photo.service.impl;

import cn.lingnan.photo.entity.TpAlbum;
import cn.lingnan.photo.entity.TpImage;
import cn.lingnan.photo.exception.BusinessException;
import cn.lingnan.photo.mapper.TpCollectionMapper;
import cn.lingnan.photo.mapper.TpImageMapper;
import cn.lingnan.photo.mapper.TpOrderMapper;
import cn.lingnan.photo.service.TpAlbumService;
import cn.lingnan.photo.service.TpUserService;
import cn.lingnan.photo.util.MinIOUtil;
import cn.lingnan.photo.vo.UpdateImageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("图片服务测试")
class TpImageServiceImplTest {

    @Mock
    private TpImageMapper imageMapper;
    @Mock
    private MinIOUtil minIOUtil;
    @Mock
    private TpAlbumService albumService;
    @Mock
    private TpOrderMapper orderMapper;
    @Mock
    private TpUserService userService;
    @Mock
    private TpCollectionMapper collectionMapper;

    @InjectMocks
    private TpImageServiceImpl imageService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(imageService, "baseMapper", imageMapper);
    }

    @Nested
    @DisplayName("上传校验")
    class UploadValidationTests {

        @Test
        @DisplayName("标题长度不足2字符时抛出异常")
        void shouldRejectShortTitle() {
            MockMultipartFile file = new MockMultipartFile(
                    "imageFile", "test.jpg", "image/jpeg", "test".getBytes());

            BusinessException ex = assertThrows(BusinessException.class, () ->
                    imageService.uploadImage(1, file, 1, "A", null, null, BigDecimal.ZERO, 0));
            assertTrue(ex.getMessage().contains("标题"));
        }

        @Test
        @DisplayName("价格不能为负数")
        void shouldRejectNegativePrice() {
            MockMultipartFile file = new MockMultipartFile(
                    "imageFile", "test.jpg", "image/jpeg", "test".getBytes());

            BusinessException ex = assertThrows(BusinessException.class, () ->
                    imageService.uploadImage(1, file, 1, "Valid Title", null, null,
                            BigDecimal.valueOf(-1), 0));
            assertTrue(ex.getMessage().contains("负数"));
        }

        @Test
        @DisplayName("不支持的图片格式时抛出异常")
        void shouldRejectUnsupportedFormat() {
            MockMultipartFile file = new MockMultipartFile(
                    "imageFile", "test.gif", "image/gif", "test".getBytes());

            BusinessException ex = assertThrows(BusinessException.class, () ->
                    imageService.uploadImage(1, file, 1, "Valid Title", null, null, BigDecimal.ZERO, 0));
            assertTrue(ex.getMessage().contains("格式"));
        }
    }

    @Nested
    @DisplayName("编辑图片")
    class UpdateImageTests {

        @Test
        @DisplayName("非拥有者编辑时抛出异常")
        void shouldFailWhenNotOwner() {
            TpImage image = new TpImage();
            image.setId(1);
            image.setUserId(2);
            image.setIsDeleted(0);

            UpdateImageRequest req = new UpdateImageRequest();
            req.setImageId(1);
            req.setTitle("New Title");

            when(imageMapper.selectById(1)).thenReturn(image);

            BusinessException ex = assertThrows(BusinessException.class, () ->
                    imageService.updateImage(1, req));
            assertTrue(ex.getMessage().contains("无权限"));
        }
    }

    @Nested
    @DisplayName("删除图片")
    class DeleteImageTests {

        @Test
        @DisplayName("非拥有者删除时抛出异常")
        void shouldFailWhenNotOwnerOnDelete() {
            TpImage image = new TpImage();
            image.setId(1);
            image.setUserId(2);
            image.setIsDeleted(0);

            when(imageMapper.selectById(1)).thenReturn(image);

            BusinessException ex = assertThrows(BusinessException.class, () ->
                    imageService.deleteImage(1, 1));
            assertTrue(ex.getMessage().contains("无权限"));
        }
    }
}
