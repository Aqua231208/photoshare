package cn.lingnan.photo.util;

import cn.lingnan.photo.config.MinIOConfig;
import cn.lingnan.photo.exception.BusinessException;
import io.minio.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

/**
 * MinIO工具类
 */
@Slf4j
@Component
public class MinIOUtil {

    @Autowired
    private MinioClient minioClient;

    @Autowired
    private MinIOConfig minIOConfig;

    /**
     * 检查存储桶是否存在，不存在则创建
     */
    public void ensureBucketExists(String bucketName) {
        try {
            boolean found = minioClient.bucketExists(BucketExistsArgs.builder()
                    .bucket(bucketName)
                    .build());
            if (!found) {
                minioClient.makeBucket(MakeBucketArgs.builder()
                        .bucket(bucketName)
                        .build());
                log.info("创建存储桶: {}", bucketName);
            }
        } catch (Exception e) {
            log.error("检查或创建存储桶失败: {}", bucketName, e);
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "存储桶操作失败");
        }
    }

    /**
     * 上传文件
     *
     * @param file       文件
     * @param bucketName 存储桶名称
     * @param folder     文件夹路径（可为空）
     * @return 文件访问URL
     */
    public String uploadFile(MultipartFile file, String bucketName, String folder) {
        try {
            // 确保存储桶存在
            ensureBucketExists(bucketName);

            // 生成文件名
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String fileName = generateFileName(extension);

            // 构建对象名称（包含文件夹路径）
            String objectName = folder != null && !folder.isEmpty() 
                    ? folder + "/" + fileName 
                    : fileName;

            // 上传文件
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());

            // 返回文件访问URL
            return getFileUrl(bucketName, objectName);
        } catch (Exception e) {
            log.error("上传文件失败", e);
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 上传图片（原图）
     *
     * @param file 图片文件
     * @return 图片访问URL
     */
    public String uploadImage(MultipartFile file) {
        return uploadFile(file, minIOConfig.getImageBucket(), "original");
    }

    /**
     * 上传缩略图
     *
     * @param file 缩略图文件
     * @return 缩略图访问URL
     */
    public String uploadThumb(MultipartFile file) {
        return uploadFile(file, minIOConfig.getThumbBucket(), "thumb");
    }

    /**
     * 使用字节数组上传缩略图
     *
     * @param bytes      图片字节数据
     * @param contentType 内容类型
     * @param extension   文件扩展名（如 .jpg）
     * @return 缩略图访问URL
     */
    public String uploadThumbBytes(byte[] bytes, String contentType, String extension) {
        try {
            // 确保存储桶存在
            String bucketName = minIOConfig.getThumbBucket();
            ensureBucketExists(bucketName);

            // 生成文件名
            String fileName = generateFileName(extension);
            String objectName = "thumb/" + fileName;

            // 上传字节流
            ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .stream(bais, bytes.length, -1)
                    .contentType(contentType)
                    .build());

            return getFileUrl(bucketName, objectName);
        } catch (Exception e) {
            log.error("上传缩略图失败", e);
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "缩略图上传失败: " + e.getMessage());
        }
    }

    /**
     * 上传用户头像
     *
     * @param file 头像文件
     * @return 头像访问URL
     */
    public String uploadAvatar(MultipartFile file) {
        // 使用单独的头像存储桶，存储在avatar文件夹下，便于与原图/缩略图分离管理权限
        return uploadFile(file, minIOConfig.getAvatarBucket(), "avatar");
    }

    /**
     * 删除文件
     *
     * @param bucketName 存储桶名称
     * @param objectName 对象名称（文件路径）
     */
    public void deleteFile(String bucketName, String objectName) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build());
            log.info("删除文件成功: {}/{}", bucketName, objectName);
        } catch (Exception e) {
            log.error("删除文件失败: {}/{}", bucketName, objectName, e);
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "文件删除失败");
        }
    }

    /**
     * 根据URL删除文件
     *
     * @param fileUrl 文件URL
     */
    public void deleteFileByUrl(String fileUrl) {
        if (fileUrl == null || fileUrl.isEmpty()) {
            return;
        }
        try {
            // 从URL中提取存储桶和对象名称
            // URL格式: http://localhost:9000/bucket-name/object-name
            // 或: http://localhost:9000/bucket-name/avatar/2026/01/12/xxx.jpg
            String url = fileUrl.trim();
            
            // 移除协议前缀（http:// 或 https://）
            if (url.startsWith("http://")) {
                url = url.substring(7);
            } else if (url.startsWith("https://")) {
                url = url.substring(8);
            }
            
            // 移除endpoint前缀
            String endpoint = minIOConfig.getEndpoint();
            if (endpoint.startsWith("http://")) {
                endpoint = endpoint.substring(7);
            } else if (endpoint.startsWith("https://")) {
                endpoint = endpoint.substring(8);
            }
            
            if (url.startsWith(endpoint + "/")) {
                url = url.substring(endpoint.length() + 1);
            } else if (url.startsWith(endpoint)) {
                url = url.substring(endpoint.length());
                if (url.startsWith("/")) {
                    url = url.substring(1);
                }
            }
            
            // 移除查询参数（如果有）
            int queryIndex = url.indexOf("?");
            if (queryIndex > 0) {
                url = url.substring(0, queryIndex);
            }
            
            // 提取存储桶和对象名称
            int firstSlash = url.indexOf("/");
            if (firstSlash > 0) {
                String bucketName = url.substring(0, firstSlash);
                String objectName = url.substring(firstSlash + 1);
                deleteFile(bucketName, objectName);
                log.info("根据URL删除文件成功: bucket={}, object={}", bucketName, objectName);
            } else {
                log.warn("无法解析文件URL格式: {}", fileUrl);
            }
        } catch (Exception e) {
            log.error("根据URL删除文件失败: {}", fileUrl, e);
        }
    }

    /**
     * 获取文件输入流
     *
     * @param bucketName 存储桶名称
     * @param objectName 对象名称
     * @return 文件输入流
     */
    public InputStream getFileInputStream(String bucketName, String objectName) {
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build());
        } catch (Exception e) {
            log.error("获取文件输入流失败: {}/{}", bucketName, objectName, e);
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "获取文件失败");
        }
    }

    /**
     * 根据URL获取文件输入流
     *
     * @param fileUrl 文件URL
     * @return 文件输入流
     */
    public InputStream getFileInputStreamByUrl(String fileUrl) {
        if (fileUrl == null || fileUrl.isEmpty()) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "文件URL不能为空");
        }
        try {
            // 从URL中提取存储桶和对象名称
            String url = fileUrl.replace(minIOConfig.getEndpoint() + "/", "");
            int firstSlash = url.indexOf("/");
            if (firstSlash > 0) {
                String bucketName = url.substring(0, firstSlash);
                String objectName = url.substring(firstSlash + 1);
                return getFileInputStream(bucketName, objectName);
            }
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR, "无效的文件URL");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据URL获取文件输入流失败: {}", fileUrl, e);
            throw new BusinessException(ResultCodeEnum.SERVER_ERROR, "获取文件失败");
        }
    }

    /**
     * 获取文件访问URL
     *
     * @param bucketName 存储桶名称
     * @param objectName 对象名称
     * @return 文件访问URL
     */
    public String getFileUrl(String bucketName, String objectName) {
        return minIOConfig.getEndpoint() + "/" + bucketName + "/" + objectName;
    }

    /**
     * 生成文件名（日期/UUID.扩展名）
     *
     * @param extension 文件扩展名
     * @return 文件名
     */
    private String generateFileName(String extension) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd");
        String datePath = sdf.format(new Date());
        String uuid = UUID.randomUUID().toString().replace("-", "");
        return datePath + "/" + uuid + extension;
    }

    /**
     * 检查文件是否存在
     *
     * @param bucketName 存储桶名称
     * @param objectName 对象名称
     * @return 是否存在
     */
    public boolean fileExists(String bucketName, String objectName) {
        try {
            minioClient.statObject(StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

