package com.sentinelai.backend.common.repository;

import com.sentinelai.backend.common.audit.BaseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.repository.NoRepositoryBean;
import java.util.List;
import java.util.Optional;

/**
 * Common repository contract extended by every module's Mongo repository
 * instead of {@link MongoRepository} directly.
 *
 * <p>Adds soft-delete-aware finders on top of {@link BaseEntity#isDeleted()}.
 * {@code @NoRepositoryBean} prevents Spring Data from trying to instantiate
 * this interface itself - only concrete sub-interfaces (e.g.
 * {@code AssetRepository extends BaseRepository<Asset>}) become beans.</p>
 *
 * @param <T> the entity type, must extend {@link BaseEntity}
 */
@NoRepositoryBean
public interface BaseRepository<T extends BaseEntity> extends MongoRepository<T, String> {

    List<T> findAllByDeletedFalse();

    Page<T> findAllByDeletedFalse(Pageable pageable);

    Optional<T> findByIdAndDeletedFalse(String id);

    boolean existsByIdAndDeletedFalse(String id);

    long countByDeletedFalse();
}
