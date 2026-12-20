package in.saharabazaar.erp.people;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.people.PeopleDtos.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

/** Performance, tasks, training, communication (Blueprint #13–15, #21). */
@Service
public class PeopleService {

    private final KpiReviewRepository kpis;
    private final HrTaskRepository tasks;
    private final TrainingRepository trainings;
    private final CommunicationRepository comms;

    public PeopleService(KpiReviewRepository kpis, HrTaskRepository tasks,
                         TrainingRepository trainings, CommunicationRepository comms) {
        this.kpis = kpis;
        this.tasks = tasks;
        this.trainings = trainings;
        this.comms = comms;
    }

    // ---- KPI ----
    @Transactional(readOnly = true)
    public Page<KpiReview> listKpis(UUID companyId, Pageable p) { return kpis.findByCompanyId(companyId, p); }

    @Transactional
    public KpiReview createKpi(UUID companyId, UUID actorId, CreateKpiRequest req) {
        KpiReview k = new KpiReview();
        k.setCompanyId(companyId);
        k.setEmployeeId(req.employeeId());
        k.setPeriodCode(req.periodCode());
        k.setKpiArea(req.kpiArea());
        k.setScore(req.score());
        k.setRating(req.rating());
        k.setRemarks(req.remarks());
        k.setReviewerId(actorId);
        k.setStatus("DRAFT");
        return kpis.save(k);
    }

    @Transactional
    public KpiReview finalizeKpi(UUID companyId, UUID id) {
        KpiReview k = kpis.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Review not found: " + id));
        k.setStatus("FINALIZED");
        return kpis.save(k);
    }

    // ---- Tasks ----
    @Transactional(readOnly = true)
    public Page<HrTask> listTasks(UUID companyId, Pageable p) { return tasks.findByCompanyId(companyId, p); }

    @Transactional
    public HrTask createTask(UUID companyId, CreateTaskRequest req) {
        HrTask t = new HrTask();
        t.setCompanyId(companyId);
        t.setTitle(req.title());
        t.setDetail(req.detail());
        t.setTaskType(req.taskType() != null ? req.taskType() : "ADHOC");
        t.setAssignedTo(req.assignedTo());
        t.setDueDate(req.dueDate());
        t.setPriority(req.priority() != null ? req.priority() : "NORMAL");
        t.setStatus("PENDING");
        return tasks.save(t);
    }

    @Transactional
    public HrTask setTaskStatus(UUID companyId, UUID id, String status) {
        HrTask t = tasks.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Task not found: " + id));
        t.setStatus(status);
        return tasks.save(t);
    }

    // ---- Training ----
    @Transactional(readOnly = true)
    public Page<Training> listTrainings(UUID companyId, Pageable p) { return trainings.findByCompanyId(companyId, p); }

    @Transactional
    public Training createTraining(UUID companyId, CreateTrainingRequest req) {
        Training t = new Training();
        t.setCompanyId(companyId);
        t.setTitle(req.title());
        t.setTrainingType(req.trainingType());
        t.setEmployeeId(req.employeeId());
        t.setAssignedDate(req.assignedDate());
        t.setExpiryDate(req.expiryDate());
        t.setStatus("ASSIGNED");
        return trainings.save(t);
    }

    @Transactional
    public Training completeTraining(UUID companyId, UUID id) {
        Training t = trainings.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Training not found: " + id));
        t.setStatus("COMPLETED");
        t.setCompletedDate(LocalDate.now());
        return trainings.save(t);
    }

    // ---- Communication ----
    @Transactional(readOnly = true)
    public Page<Communication> listComms(UUID companyId, Pageable p) { return comms.findByCompanyId(companyId, p); }

    @Transactional
    public Communication createComm(UUID companyId, UUID actorId, CreateCommRequest req) {
        Communication c = new Communication();
        c.setCompanyId(companyId);
        c.setTitle(req.title());
        c.setBody(req.body());
        c.setAudience(req.audience() != null ? req.audience() : "ALL");
        c.setCreatedBy(actorId);
        return comms.save(c);
    }
}
