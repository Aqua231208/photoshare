package cn.lingnan.photo.service;

import cn.lingnan.photo.document.PhotoImageDocument;
import cn.lingnan.photo.vo.HallImageVO;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.HighlightQuery;
import org.springframework.data.elasticsearch.core.query.highlight.Highlight;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightField;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightFieldParameters;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ImageSearchService {

    private static final IndexCoordinates INDEX = IndexCoordinates.of("photo_images");

    private final ElasticsearchOperations esOps;

    public ImageSearchService(ElasticsearchOperations esOps) {
        this.esOps = esOps;
    }

    /** 全文搜索 + 高亮 */
    public SearchResult search(String keyword, Integer isFree, Integer sortType,
                                BigDecimal priceMin, BigDecimal priceMax,
                                int pageNum, int pageSize) {
        List<Query> must = new ArrayList<>();
        must.add(Query.of(q -> q.term(t -> t.field("auditStatus").value(1))));

        if (keyword != null && !keyword.isBlank()) {
            must.add(Query.of(q -> q.multiMatch(mm -> mm
                    .fields("title^3", "tags^2", "desc")
                    .query(keyword))));
        }

        List<Query> filters = new ArrayList<>();
        if (isFree != null && isFree == 1) {
            filters.add(Query.of(q -> q.term(t -> t.field("isFree").value(true))));
        } else if (isFree != null && isFree == 2) {
            filters.add(Query.of(q -> q.term(t -> t.field("isFree").value(false))));
        }
        if (priceMin != null) {
            filters.add(Query.of(q -> q.range(r -> r
                    .number(n -> n.field("price").gte(priceMin.doubleValue())))));
        }
        if (priceMax != null) {
            filters.add(Query.of(q -> q.range(r -> r
                    .number(n -> n.field("price").lte(priceMax.doubleValue())))));
        }

        Query boolQuery = Query.of(q -> q.bool(b -> {
            b.must(must);
            if (!filters.isEmpty()) b.filter(filters);
            return b;
        }));

        String sortField = switch (sortType != null ? sortType : 1) {
            case 2 -> "collectCount";
            case 3 -> "viewCount";
            default -> "createTime";
        };

        Highlight highlight = new Highlight(
                List.of(
                        new HighlightField("title",
                                HighlightFieldParameters.builder().withFragmentSize(100).withNumberOfFragments(1).build()),
                        new HighlightField("desc",
                                HighlightFieldParameters.builder().withFragmentSize(200).withNumberOfFragments(3).build())
                )
        );

        SortOptions sort = new SortOptions.Builder()
                .field(f -> f.field(sortField).order(SortOrder.Desc))
                .build();

        NativeQuery query = NativeQuery.builder()
                .withQuery(boolQuery)
                .withSort(sort)
                .withHighlightQuery(new HighlightQuery(highlight, PhotoImageDocument.class))
                .withPageable(PageRequest.of(pageNum - 1, pageSize))
                .build();

        SearchHits<PhotoImageDocument> hits = esOps.search(query, PhotoImageDocument.class, INDEX);

        List<HallImageVO> images = new ArrayList<>();
        for (SearchHit<PhotoImageDocument> hit : hits) {
            PhotoImageDocument doc = hit.getContent();
            HallImageVO vo = new HallImageVO();
            vo.setImageId(doc.getImageId());
            vo.setThumbUrl(doc.getThumbUrl());
            List<String> t = hit.getHighlightField("title");
            vo.setTitle(t.isEmpty() ? doc.getTitle() : String.join("", t));
            vo.setTags(doc.getTags());
            vo.setPrice(doc.getPrice());
            vo.setAuthorId(doc.getAuthorId());
            vo.setAuthorName(doc.getAuthorName());
            vo.setAuthorAvatar(doc.getAuthorAvatar());
            vo.setCollectCount(doc.getCollectCount());
            vo.setViewCount(doc.getViewCount());
            images.add(vo);
        }

        return new SearchResult(hits.getTotalHits(), images);
    }

    /** 搜索建议/自动补全 */
    public List<String> suggest(String prefix, int limit) {
        if (prefix == null || prefix.isBlank()) return Collections.emptyList();
        NativeQuery query = NativeQuery.builder()
                .withQuery(Query.of(q -> q.matchPhrasePrefix(
                        mpp -> mpp.field("title").query(prefix))))
                .withPageable(PageRequest.of(0, limit))
                .build();
        return esOps.search(query, PhotoImageDocument.class, INDEX)
                .getSearchHits().stream()
                .map(h -> h.getContent().getTitle())
                .distinct().collect(Collectors.toList());
    }

    public record SearchResult(long total, List<HallImageVO> list) {}
}
