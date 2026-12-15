package com.sentinelai.backend.incident.service;

import com.sentinelai.backend.common.annotation.Auditable;
import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.common.exception.ResourceNotFoundException;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.incident.dto.request.AddIncidentNoteRequest;
import com.sentinelai.backend.incident.dto.request.AssignIncidentRequest;
import com.sentinelai.backend.incident.dto.request.CreateIncidentRequest;
import com.sentinelai.backend.incident.dto.request.IncidentFilterRequest;
import com.sentinelai.backend.incident.dto.request.UpdateIncidentRequest;
import com.sentinelai.backend.incident.dto.request.UpdateIncidentStatusRequest;
import com.sentinelai.backend.incident.dto.response.IncidentResponse;
import com.sentinelai.backend.incident.dto.response.IncidentStatisticsResponse;
import com.sentinelai.backend.incident.dto.response.IncidentUserDto;
import com.sentinelai.backend.incident.mapper.IncidentMapper;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentCategory;
import com.sentinelai.backend.incident.model.IncidentNote;
import com.sentinelai.backend.incident.model.IncidentSeverity;
import com.sentinelai.backend.incident.model.IncidentStatus;
import com.sentinelai.backend.incident.model.TimelineEvent;
import com.sentinelai.backend.incident.model.TimelineEventType;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.notification.model.NotificationType;
import com.sentinelai.backend.notification.service.NotificationService;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.model.UserStatus;
import com.sentinelai.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IncidentServiceImpl implements IncidentService {

    private static final String SEQUENCE_NAME = "incident_seq";
    private static final String ID_PREFIX = "INC";

    private final IncidentRepository incidentRepository;
    private final IncidentMapper incidentMapper;
    private final UserService userService;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final NotificationService notificationService;

    @Override
    @Auditable(action = "INCIDENT_CREATED", entityType = "Incident")
    public IncidentResponse create(CreateIncidentRequest request, String reporterId) {
        User reporter = userService.findById(reporterId);

        Incident incident = incidentMapper.toEntity(request);
        incident.setId(sequenceGeneratorService.nextFormattedId(SEQUENCE_NAME, ID_PREFIX));
        incident.setReporterId(reporterId);
        incident.setStatus(IncidentStatus.OPEN);
        if (incident.getPriority() == null) {
            incident.setPriority(defaultPriorityFor(incident.getSeverity()));
        }
        incident.getTimeline().add(timelineEvent(
                TimelineEventType.INFO, "Incident Created",
                "Reported by " + reporter.getName(), reporter.getName()));

        Incident saved = incidentRepository.save(incident);
        
        // Notify Admins
        userService.findAdmins().forEach(admin -> {
            notificationService.createNotification(
                    admin.getId(),
                    NotificationType.INCIDENT_CREATED,
                    "New Incident Reported",
                    "Incident " + saved.getId() + " has been reported by " + reporter.getName(),
                    saved.getId(),
                    Map.of("screen", "incident-details")
            );
        });

        return buildResponse(saved);
    }

    @Override
    public IncidentResponse getById(String id, String actorId) {
        Incident incident = findActiveOrThrow(id);
        authorizeResource(incident, actorId);
        return buildResponse(incident);
    }

    @Override
    public Page<IncidentResponse> search(IncidentFilterRequest filter, Pageable pageable, String actorId) {
        User actor = userService.findById(actorId);
        UserRole role = actor.getRole();

        IncidentSeverity severity = parseSeverityOrNull(filter.getSeverity());
        IncidentStatus status = parseStatusOrNull(filter.getStatus());
        IncidentCategory category = parseCategoryOrNull(filter.getCategory());
        String assigneeId = IncidentFilterRequest.isBlankOrAll(filter.getAssignee()) ? null : filter.getAssignee();
        String reporterId = IncidentFilterRequest.isBlankOrAll(filter.getReporterId()) ? null : filter.getReporterId();
        String affectedAsset = IncidentFilterRequest.isBlankOrAll(filter.getAffectedAsset()) ? null : filter.getAffectedAsset();
        String search = IncidentFilterRequest.isBlankOrAll(filter.getSearch()) ? null : filter.getSearch();

        if (role == UserRole.EMPLOYEE) {
            reporterId = actorId;
        } else if (role == UserRole.SECURITY_ANALYST || role == UserRole.SOC_ANALYST || role == UserRole.ISSUE_SOLVER) {
            assigneeId = actorId;
        }

        Page<Incident> page = incidentRepository.search(severity, status, category, assigneeId, filter.getAssigned(), reporterId, affectedAsset, search, pageable);
        return page.map(this::buildResponse);
    }

    @Override
    @Auditable(action = "INCIDENT_UPDATED", entityType = "Incident")
    public IncidentResponse update(String id, UpdateIncidentRequest request, String actorId) {
        Incident incident = findActiveOrThrow(id);
        authorizeResource(incident, actorId);
        
        incidentMapper.updateEntityFromRequest(request, incident);
        Incident saved = incidentRepository.save(incident);
        return buildResponse(saved);
    }

    @Override
    @Auditable(action = "INCIDENT_DELETED", entityType = "Incident")
    public void delete(String id, String actorId) {
        Incident incident = findActiveOrThrow(id);
        authorizeResource(incident, actorId);
        
        User actor = userService.findById(actorId);
        if (actor.getRole() != UserRole.SUPER_ADMIN && actor.getRole() != UserRole.ADMIN) {
            throw new ForbiddenException("Access denied: Only administrators can delete incidents.");
        }
        
        incident.setDeleted(true);
        incidentRepository.save(incident);
    }

    @Override
    @Auditable(action = "INCIDENT_STATUS_CHANGED", entityType = "Incident")
    public IncidentResponse updateStatus(String id, UpdateIncidentStatusRequest request, String actorId) {
        Incident incident = findActiveOrThrow(id);
        authorizeResource(incident, actorId);
        
        User actor = userService.findById(actorId);
        UserRole role = actor.getRole();
        
        IncidentStatus previousStatus = incident.getStatus();
        IncidentStatus newStatus = IncidentStatus.fromValue(request.getStatus());

        validateTransition(previousStatus, newStatus);

        if (role == UserRole.EMPLOYEE) {
            throw new ForbiddenException("Access denied: Employees cannot change incident status.");
        }
        if (role == UserRole.SECURITY_ANALYST || role == UserRole.SOC_ANALYST || role == UserRole.ISSUE_SOLVER) {
            if (newStatus != IncidentStatus.IN_PROGRESS && newStatus != IncidentStatus.RESOLVED) {
                throw new ForbiddenException("Access denied: Solvers can only change status to IN_PROGRESS or RESOLVED.");
            }
        }

        Instant now = Instant.now();

        if (newStatus == IncidentStatus.RESOLVED && previousStatus != IncidentStatus.RESOLVED) {
            incident.setResolvedAt(now);
            if (incident.getCreatedAt() != null) {
                double minutes = Duration.between(incident.getCreatedAt(), now).toSeconds() / 60.0;
                incident.getMetrics().setMttr(minutes);
            }
        }
        if (newStatus == IncidentStatus.CLOSED && incident.getClosedAt() == null) {
            incident.setClosedAt(now);
        }

        String actorName = actor.getName();
        String description = (request.getNote() != null && !request.getNote().isBlank())
                ? request.getNote()
                : "Status changed from " + previousStatus.getValue() + " to " + newStatus.getValue();

        incident.getTimeline().add(timelineEvent(
                TimelineEventType.INFO, "Status Updated", description, actorName));
        incident.setStatus(newStatus);

        Incident saved = incidentRepository.save(incident);
        
        // Notify
        NotificationType type = (newStatus == IncidentStatus.RESOLVED) ? NotificationType.INCIDENT_RESOLVED :
                (newStatus == IncidentStatus.CLOSED) ? NotificationType.INCIDENT_CLOSED : NotificationType.STATUS_CHANGED;
        
        String msg = "Incident " + saved.getId() + " status changed from " + previousStatus.getValue() + " to " + newStatus.getValue();
        
        if (!actorId.equals(saved.getReporterId())) {
            notificationService.createNotification(saved.getReporterId(), type, "Status Updated", msg, saved.getId(), Map.of("screen", "incident-details"));
        }
        if (saved.getAssigneeId() != null && !actorId.equals(saved.getAssigneeId())) {
            notificationService.createNotification(saved.getAssigneeId(), type, "Status Updated", msg, saved.getId(), Map.of("screen", "incident-details"));
        }

        return buildResponse(saved);
    }

    @Override
    @Auditable(action = "INCIDENT_ASSIGNED", entityType = "Incident")
    public IncidentResponse assign(String id, AssignIncidentRequest request, String actorId) {
        Incident incident = findActiveOrThrow(id);
        
        User actor = userService.findById(actorId);
        UserRole role = actor.getRole();

        if (role != UserRole.SUPER_ADMIN && role != UserRole.ADMIN) {
            throw new ForbiddenException("Access denied: Only administrators can assign incidents.");
        }
        
        String actorName = actor.getName();
        String previousAssigneeId = incident.getAssigneeId();

        if (request.getAssigneeId() == null || request.getAssigneeId().isBlank()) {
            incident.setAssigneeId(null);
            incident.getTimeline().add(timelineEvent(
                    TimelineEventType.INFO, "Unassigned", "Incident unassigned", actorName));
            if (incident.getStatus() == IncidentStatus.ASSIGNED) {
                incident.setStatus(IncidentStatus.OPEN);
            }
        } else {
            User assignee = userService.findById(request.getAssigneeId());
            if (assignee.getStatus() != UserStatus.ACTIVE || assignee.isDeleted()) {
                throw new BadRequestException("Cannot assign incident to an inactive or deleted user.");
            }
            if (!isAssignableRole(assignee.getRole())) {
                throw new BadRequestException("Cannot assign incident to user with role: "
                        + (assignee.getRole() != null ? assignee.getRole().getValue() : "unknown"));
            }
            incident.setAssigneeId(assignee.getId());
            incident.getTimeline().add(timelineEvent(
                    TimelineEventType.INFO, "Assigned", "Assigned to " + assignee.getName(), actorName));
            if (incident.getStatus() == IncidentStatus.OPEN) {
                incident.setStatus(IncidentStatus.ASSIGNED);
            }
        }

        Incident saved = incidentRepository.save(incident);
        
        // Notify
        if (request.getAssigneeId() != null && !request.getAssigneeId().isBlank()) {
            NotificationType type = (previousAssigneeId != null && !previousAssigneeId.isBlank()) ? 
                    NotificationType.INCIDENT_REASSIGNED : NotificationType.INCIDENT_ASSIGNED;
            
            notificationService.createNotification(
                    request.getAssigneeId(),
                    type,
                    "Incident Assigned",
                    "Incident " + saved.getId() + " has been assigned to you by " + actorName,
                    saved.getId(),
                    Map.of("screen", "incident-details")
            );
        }

        return buildResponse(saved);
    }
    
    @Override
    @Auditable(action = "INCIDENT_NOTE_ADDED", entityType = "Incident")
    public IncidentResponse addNote(String id, AddIncidentNoteRequest request, String actorId) {
        Incident incident = findActiveOrThrow(id);
        authorizeResource(incident, actorId);

        User actor = userService.findById(actorId);

        IncidentNote note = IncidentNote.builder()
                .id(UUID.randomUUID().toString())
                .authorId(actorId)
                .content(request.getContent())
                .createdAt(Instant.now())
                .isInternal(false)
                .build();
        
        incident.getNotes().add(note);

        incident.getTimeline().add(timelineEvent(
                TimelineEventType.INFO, "Note Added", "Note added by " + actor.getName(), actor.getName()));
        
        Incident saved = incidentRepository.save(incident);
        
        // Notify
        String msg = actor.getName() + " added a note to incident " + saved.getId();
        if (!actorId.equals(saved.getReporterId())) {
            notificationService.createNotification(saved.getReporterId(), NotificationType.COMMENT_ADDED, "New Note Added", msg, saved.getId(), Map.of("screen", "incident-details"));
        }
        if (saved.getAssigneeId() != null && !actorId.equals(saved.getAssigneeId())) {
            notificationService.createNotification(saved.getAssigneeId(), NotificationType.COMMENT_ADDED, "New Note Added", msg, saved.getId(), Map.of("screen", "incident-details"));
        }

        return buildResponse(saved);
    }

    @Override
    public IncidentStatisticsResponse getStats() {
        long total = incidentRepository.countByDeletedFalse();
        long open = incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.OPEN);
        long inProgress = incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.IN_PROGRESS);
        long resolved = incidentRepository.countByDeletedFalseAndStatus(IncidentStatus.RESOLVED);
        long critical = incidentRepository.countByDeletedFalseAndSeverity(IncidentSeverity.CRITICAL);
        long high = incidentRepository.countByDeletedFalseAndSeverity(IncidentSeverity.HIGH);
        long medium = incidentRepository.countByDeletedFalseAndSeverity(IncidentSeverity.MEDIUM);
        long low = incidentRepository.countByDeletedFalseAndSeverity(IncidentSeverity.LOW);

        double mttrMinutes = incidentRepository.averageMttr();
        double avgResolutionTimeHours = mttrMinutes / 60.0;
        double roundedHours = Math.round(avgResolutionTimeHours * 100.0) / 100.0;
        double roundedMinutes = Math.round(mttrMinutes * 10.0) / 10.0;

        return IncidentStatisticsResponse.builder()
                .total(total)
                .open(open)
                .inProgress(inProgress)
                .resolved(resolved)
                .critical(critical)
                .high(high)
                .medium(medium)
                .low(low)
                .avgResolutionTime(roundedHours)
                .mttr(roundedMinutes)
                .build();
    }

    // --- helpers ---

    private void authorizeResource(Incident incident, String actorId) {
        User actor = userService.findById(actorId);
        UserRole role = actor.getRole();
        
        if (role == UserRole.SUPER_ADMIN || role == UserRole.ADMIN) {
            return;
        }
        if (role == UserRole.EMPLOYEE) {
            if (!actorId.equals(incident.getReporterId())) {
                throw new ForbiddenException("Access denied: You can only access incidents you reported.");
            }
            return;
        }
        if (role == UserRole.SECURITY_ANALYST || role == UserRole.SOC_ANALYST || role == UserRole.ISSUE_SOLVER) {
            if (!actorId.equals(incident.getAssigneeId())) {
                throw new ForbiddenException("Access denied: You can only access incidents assigned to you.");
            }
            return;
        }
        
        throw new ForbiddenException("Access denied: Your role does not allow accessing this incident.");
    }

    private boolean isAssignableRole(UserRole role) {
        return role == UserRole.ISSUE_SOLVER
                || role == UserRole.SECURITY_ANALYST
                || role == UserRole.SOC_ANALYST
                || role == UserRole.ADMIN
                || role == UserRole.SUPER_ADMIN;
    }
    
    private void validateTransition(IncidentStatus from, IncidentStatus to) {
        if (from == to) return;
        boolean valid = switch (from) {
            case OPEN -> to == IncidentStatus.ASSIGNED || to == IncidentStatus.IN_PROGRESS;
            case ASSIGNED -> to == IncidentStatus.IN_PROGRESS;
            case IN_PROGRESS -> to == IncidentStatus.RESOLVED;
            case RESOLVED -> to == IncidentStatus.CLOSED;
            default -> false; 
        };
        if (!valid) {
            throw new BadRequestException("Invalid status transition from " + from.getValue() + " to " + to.getValue());
        }
    }

    private Incident findActiveOrThrow(String id) {
        return incidentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Incident", id));
    }

    private IncidentResponse buildResponse(Incident incident) {
        IncidentUserDto assignee = resolveUser(incident.getAssigneeId());
        IncidentUserDto reporter = resolveUser(incident.getReporterId());

        Set<String> authorIds = new HashSet<>();
        if (incident.getNotes() != null) {
            incident.getNotes().forEach(note -> authorIds.add(note.getAuthorId()));
        }
        Map<String, IncidentUserDto> usersById = new HashMap<>();
        for (String authorId : authorIds) {
            IncidentUserDto dto = resolveUser(authorId);
            if (dto != null) {
                usersById.put(authorId, dto);
            }
        }

        return incidentMapper.toResponse(incident, assignee, reporter, usersById);
    }

    private IncidentUserDto resolveUser(String userId) {
        if (userId == null || userId.isBlank()) {
            return null;
        }
        try {
            return incidentMapper.toUserDto(userService.findById(userId));
        } catch (ResourceNotFoundException ex) {
            return null;
        }
    }

    private TimelineEvent timelineEvent(TimelineEventType type, String title, String description, String user) {
        return TimelineEvent.builder()
                .id(UUID.randomUUID().toString())
                .timestamp(Instant.now())
                .type(type)
                .title(title)
                .description(description)
                .user(user)
                .build();
    }

    private com.sentinelai.backend.incident.model.IncidentPriority defaultPriorityFor(IncidentSeverity severity) {
        if (severity == null) {
            return com.sentinelai.backend.incident.model.IncidentPriority.P4;
        }
        return switch (severity) {
            case CRITICAL -> com.sentinelai.backend.incident.model.IncidentPriority.P1;
            case HIGH -> com.sentinelai.backend.incident.model.IncidentPriority.P2;
            case MEDIUM -> com.sentinelai.backend.incident.model.IncidentPriority.P3;
            case LOW, INFO -> com.sentinelai.backend.incident.model.IncidentPriority.P4;
        };
    }

    private IncidentSeverity parseSeverityOrNull(String value) {
        if (IncidentFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return IncidentSeverity.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid severity: " + value);
        }
    }

    private IncidentStatus parseStatusOrNull(String value) {
        if (IncidentFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return IncidentStatus.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid status: " + value);
        }
    }

    private IncidentCategory parseCategoryOrNull(String value) {
        if (IncidentFilterRequest.isBlankOrAll(value)) {
            return null;
        }
        try {
            return IncidentCategory.fromValue(value);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid category: " + value);
        }
    }
}
