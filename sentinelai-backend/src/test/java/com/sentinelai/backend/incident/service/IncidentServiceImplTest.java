package com.sentinelai.backend.incident.service;

import com.sentinelai.backend.common.exception.BadRequestException;
import com.sentinelai.backend.common.exception.ForbiddenException;
import com.sentinelai.backend.incident.dto.request.AddIncidentNoteRequest;
import com.sentinelai.backend.incident.dto.request.AssignIncidentRequest;
import com.sentinelai.backend.incident.dto.request.UpdateIncidentStatusRequest;
import com.sentinelai.backend.incident.dto.request.CreateIncidentRequest;
import com.sentinelai.backend.incident.mapper.IncidentMapper;
import com.sentinelai.backend.incident.model.Incident;
import com.sentinelai.backend.incident.model.IncidentStatus;
import com.sentinelai.backend.incident.repository.IncidentRepository;
import com.sentinelai.backend.common.util.SequenceGeneratorService;
import com.sentinelai.backend.notification.model.NotificationType;
import com.sentinelai.backend.notification.service.NotificationService;
import com.sentinelai.backend.user.model.User;
import com.sentinelai.backend.user.model.UserRole;
import com.sentinelai.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidentServiceImplTest {

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private IncidentMapper incidentMapper;

    @Mock
    private UserService userService;
    
    @Mock
    private SequenceGeneratorService sequenceGeneratorService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private IncidentServiceImpl incidentService;

    private Incident incident;
    private User admin;
    private User employeeA;
    private User employeeB;
    private User solverA;
    private User solverB;

    @BeforeEach
    void setUp() {
        incident = new Incident();
        incident.setId("INC-1");
        incident.setReporterId("empA");
        incident.setAssigneeId("solA");
        incident.setStatus(IncidentStatus.OPEN);
        incident.setTimeline(new ArrayList<>());
        incident.setNotes(new ArrayList<>());

        admin = new User();
        admin.setId("admin");
        admin.setRole(UserRole.ADMIN);

        employeeA = new User();
        employeeA.setId("empA");
        employeeA.setRole(UserRole.EMPLOYEE);

        employeeB = new User();
        employeeB.setId("empB");
        employeeB.setRole(UserRole.EMPLOYEE);

        solverA = new User();
        solverA.setId("solA");
        solverA.setRole(UserRole.SECURITY_ANALYST);

        solverB = new User();
        solverB.setId("solB");
        solverB.setRole(UserRole.SECURITY_ANALYST);
    }
    
    @Test
    void createIncident_notifiesAdmins() {
        when(userService.findById("empA")).thenReturn(employeeA);
        when(incidentMapper.toEntity(any())).thenReturn(incident);
        when(sequenceGeneratorService.nextFormattedId(any(), any())).thenReturn("INC-1");
        when(incidentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(userService.findAdmins()).thenReturn(List.of(admin));
        
        CreateIncidentRequest req = new CreateIncidentRequest();
        assertDoesNotThrow(() -> incidentService.create(req, "empA"));
        
        verify(notificationService).createNotification(eq("admin"), eq(NotificationType.INCIDENT_CREATED), any(), any(), eq("INC-1"), any());
    }

    // A. Status transitions
    @Test
    void statusTransition_openToAssigned_success() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("admin")).thenReturn(admin);
        when(incidentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        UpdateIncidentStatusRequest req = new UpdateIncidentStatusRequest();
        req.setStatus("assigned");
        assertDoesNotThrow(() -> incidentService.updateStatus("INC-1", req, "admin"));
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        
        verify(notificationService).createNotification(eq("empA"), eq(NotificationType.STATUS_CHANGED), any(), any(), eq("INC-1"), any());
        verify(notificationService).createNotification(eq("solA"), eq(NotificationType.STATUS_CHANGED), any(), any(), eq("INC-1"), any());
    }

    @Test
    void statusTransition_invalid_throwsBadRequest() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("admin")).thenReturn(admin);

        UpdateIncidentStatusRequest req = new UpdateIncidentStatusRequest();
        req.setStatus("resolved"); // OPEN -> RESOLVED is invalid
        assertThrows(BadRequestException.class, () -> incidentService.updateStatus("INC-1", req, "admin"));
    }

    // B. Reporter authorization
    @Test
    void reporter_canAccessOwnIncident() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("empA")).thenReturn(employeeA);
        when(incidentMapper.toResponse(any(), any(), any(), any())).thenReturn(null);
        
        assertDoesNotThrow(() -> incidentService.getById("INC-1", "empA"));
    }

    @Test
    void reporter_cannotAccessOtherIncident() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("empB")).thenReturn(employeeB);

        assertThrows(ForbiddenException.class, () -> incidentService.getById("INC-1", "empB"));
    }

    // C. Solver authorization
    @Test
    void solver_canAccessAssignedIncident() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("solA")).thenReturn(solverA);
        when(incidentMapper.toResponse(any(), any(), any(), any())).thenReturn(null);

        assertDoesNotThrow(() -> incidentService.getById("INC-1", "solA"));
    }

    @Test
    void solver_cannotAccessOtherIncident() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("solB")).thenReturn(solverB);

        assertThrows(ForbiddenException.class, () -> incidentService.getById("INC-1", "solB"));
    }

    // D. Role authorization
    @Test
    void admin_canAssign() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("admin")).thenReturn(admin);
        when(userService.findById("solB")).thenReturn(solverB);
        when(incidentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        AssignIncidentRequest req = new AssignIncidentRequest();
        req.setAssigneeId("solB");
        assertDoesNotThrow(() -> incidentService.assign("INC-1", req, "admin"));
        assertEquals("solB", incident.getAssigneeId());
        
        verify(notificationService).createNotification(eq("solB"), eq(NotificationType.INCIDENT_REASSIGNED), any(), any(), eq("INC-1"), any());
        verify(notificationService, never()).createNotification(eq("solA"), eq(NotificationType.INCIDENT_ASSIGNED), any(), any(), any(), any());
    }

    @Test
    void employee_cannotAssign() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("empA")).thenReturn(employeeA);

        AssignIncidentRequest req = new AssignIncidentRequest();
        req.setAssigneeId("solB");
        assertThrows(ForbiddenException.class, () -> incidentService.assign("INC-1", req, "empA"));
    }

    @Test
    void solver_cannotClose() {
        incident.setStatus(IncidentStatus.RESOLVED);
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("solA")).thenReturn(solverA);

        UpdateIncidentStatusRequest req = new UpdateIncidentStatusRequest();
        req.setStatus("closed");
        assertThrows(ForbiddenException.class, () -> incidentService.updateStatus("INC-1", req, "solA"));
    }

    // E. Notes
    @Test
    void authorizedUser_addsNote() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("solA")).thenReturn(solverA);
        when(incidentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        AddIncidentNoteRequest req = new AddIncidentNoteRequest();
        req.setContent("investigating");
        
        assertDoesNotThrow(() -> incidentService.addNote("INC-1", req, "solA"));
        assertEquals(1, incident.getNotes().size());
        assertEquals("investigating", incident.getNotes().get(0).getContent());
        assertFalse(incident.getTimeline().isEmpty());
        
        verify(notificationService).createNotification(eq("empA"), eq(NotificationType.COMMENT_ADDED), any(), any(), eq("INC-1"), any());
        verify(notificationService, never()).createNotification(eq("solA"), any(), any(), any(), any(), any());
    }

    @Test
    void unauthorizedUser_cannotAddNote() {
        when(incidentRepository.findByIdAndDeletedFalse("INC-1")).thenReturn(Optional.of(incident));
        when(userService.findById("empB")).thenReturn(employeeB);

        AddIncidentNoteRequest req = new AddIncidentNoteRequest();
        req.setContent("snooping");
        
        assertThrows(ForbiddenException.class, () -> incidentService.addNote("INC-1", req, "empB"));
        assertTrue(incident.getNotes().isEmpty());
    }
}
