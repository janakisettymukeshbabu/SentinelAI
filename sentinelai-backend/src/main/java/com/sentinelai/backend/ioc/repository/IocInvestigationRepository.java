package com.sentinelai.backend.ioc.repository;

import com.sentinelai.backend.common.repository.BaseRepository;
import com.sentinelai.backend.ioc.model.IocInvestigation;
import com.sentinelai.backend.ioc.model.IocInvestigationStatus;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface IocInvestigationRepository extends BaseRepository<IocInvestigation> {

    Optional<IocInvestigation> findByInvestigationIdAndDeletedFalse(String investigationId);

    List<IocInvestigation> findByIncidentIdAndDeletedFalseOrderByCreatedAtDesc(String incidentId);

    List<IocInvestigation> findBySubmittedByUserIdAndDeletedFalseOrderByCreatedAtDesc(String submittedByUserId);

    Optional<IocInvestigation> findByProviderScanIdAndDeletedFalse(String providerScanId);

    Optional<IocInvestigation> findByUrlscanUuidAndDeletedFalse(String urlscanUuid);

    Optional<IocInvestigation> findByIncidentIdAndIocValueAndDeletedFalse(String incidentId, String iocValue);

    boolean existsByIncidentIdAndIocValueAndStatusInAndDeletedFalse(
            String incidentId,
            String iocValue,
            Collection<IocInvestigationStatus> statuses
    );
}
