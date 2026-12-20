package in.saharabazaar.erp.people;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Staff task / responsibility — hr.hr_task (V021, Blueprint #14). */
@Entity
@Table(schema = "hr", name = "hr_task")
@Getter
@Setter
public class HrTask {
    @Id @UuidGenerator
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;
    @Column(name = "company_id", nullable = false) private UUID companyId;
    @Column(name = "title", nullable = false) private String title;
    @Column(name = "detail") private String detail;
    @Column(name = "task_type", nullable = false) private String taskType = "ADHOC";
    @Column(name = "assigned_to") private UUID assignedTo;
    @Column(name = "due_date") private LocalDate dueDate;
    @Column(name = "priority", nullable = false) private String priority = "NORMAL";
    @Column(name = "status", nullable = false) private String status = "PENDING";
    @Column(name = "evidence_url") private String evidenceUrl;
    @CreationTimestamp @Column(name = "created_at", updatable = false) private Instant createdAt;
}
