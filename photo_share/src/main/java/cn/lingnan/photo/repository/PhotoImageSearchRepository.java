package cn.lingnan.photo.repository;

import cn.lingnan.photo.document.PhotoImageDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface PhotoImageSearchRepository
        extends ElasticsearchRepository<PhotoImageDocument, Integer> {
}
