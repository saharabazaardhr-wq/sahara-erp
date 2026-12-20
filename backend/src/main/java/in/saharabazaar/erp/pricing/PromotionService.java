package in.saharabazaar.erp.pricing;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.pricing.dto.CreatePromotionRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PromotionService {

    private final PromotionRepository repository;

    public PromotionService(PromotionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public Page<Promotion> list(UUID companyId, Pageable pageable) {
        return repository.findByCompanyId(companyId, pageable);
    }

    @Transactional(readOnly = true)
    public Promotion get(UUID companyId, UUID id) {
        return repository.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Promotion not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Promotion> active(UUID companyId, Instant at) {
        return repository.findActive(companyId, at != null ? at : Instant.now());
    }

    @Transactional
    public Promotion create(UUID companyId, UUID actorId, CreatePromotionRequest req) {
        if (repository.existsByCompanyIdAndCode(companyId, req.code())) {
            throw new IllegalArgumentException("Promotion code already exists: " + req.code());
        }
        Promotion p = new Promotion();
        p.setCompanyId(companyId);
        p.setCode(req.code());
        p.setName(req.name());
        p.setPromoType(req.promoType());
        p.setDescription(req.description());
        p.setStartAt(req.startAt());
        p.setEndAt(req.endAt());
        p.setDowMask(req.dowMask());
        p.setTimeFrom(req.timeFrom());
        p.setTimeTo(req.timeTo());
        if (req.channel() != null) p.setChannel(req.channel());
        p.setCustomerSegment(req.customerSegment());
        if (req.stackingPriority() != null) p.setStackingPriority(req.stackingPriority());
        p.setExclusive(req.exclusive());
        p.setMarginFloorPercent(req.marginFloorPercent());
        p.setDiscountCapPercent(req.discountCapPercent());
        p.setBudgetAmount(req.budgetAmount());
        p.setStatus("DRAFT");
        p.setCreatedBy(actorId);
        p.setUpdatedBy(actorId);

        if (req.conditions() != null) {
            for (CreatePromotionRequest.Condition c : req.conditions()) {
                PromotionCondition pc = new PromotionCondition();
                pc.setScopeType(c.scopeType());
                pc.setProductId(c.productId());
                pc.setCategoryId(c.categoryId());
                pc.setBrandId(c.brandId());
                pc.setMinQty(c.minQty());
                pc.setMinAmount(c.minAmount());
                p.addCondition(pc);
            }
        }
        if (req.rewards() != null) {
            for (CreatePromotionRequest.Reward r : req.rewards()) {
                PromotionReward pr = new PromotionReward();
                pr.setRewardType(r.rewardType());
                pr.setValue(r.value());
                if (r.appliesTo() != null) pr.setAppliesTo(r.appliesTo());
                pr.setTargetProductId(r.targetProductId());
                pr.setMaxRewardQty(r.maxRewardQty());
                p.addReward(pr);
            }
        }
        return repository.save(p);
    }

    /** Approve + activate for live use (§4.8). */
    @Transactional
    public Promotion activate(UUID companyId, UUID id, UUID actorId) {
        Promotion p = get(companyId, id);
        if ("CANCELLED".equals(p.getStatus()) || "EXPIRED".equals(p.getStatus())) {
            throw new IllegalArgumentException("Promotion in status " + p.getStatus() + " cannot be activated");
        }
        p.setStatus("ACTIVE");
        p.setApprovedBy(actorId);
        p.setApprovedAt(Instant.now());
        p.setUpdatedBy(actorId);
        return repository.save(p);
    }

    @Transactional
    public Promotion pause(UUID companyId, UUID id, UUID actorId) {
        Promotion p = get(companyId, id);
        p.setStatus("PAUSED");
        p.setUpdatedBy(actorId);
        return repository.save(p);
    }
}
