package cc.aspark.searchservice.repository;

import cc.aspark.searchservice.model.document.NoteDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface NoteSearchRepository extends ElasticsearchRepository<NoteDocument, String> {
}
