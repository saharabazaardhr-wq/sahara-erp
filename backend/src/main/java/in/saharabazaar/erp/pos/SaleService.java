package in.saharabazaar.erp.pos;

import in.saharabazaar.erp.common.NotFoundException;
import in.saharabazaar.erp.inventory.InventoryService;
import in.saharabazaar.erp.inventory.StockMovement;
import in.saharabazaar.erp.inventory.StockStatus;
import in.saharabazaar.erp.pos.dto.CreateSaleRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/** POS checkout. All stock impact flows through the immutable ledger (§8.4). */
@Service
public class SaleService {

    private final SaleRepository sales;
    private final InventoryService inventory;

    public SaleService(SaleRepository sales, InventoryService inventory) {
        this.sales = sales;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public Sale get(UUID companyId, UUID id) {
        return sales.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new NotFoundException("Sale not found: " + id));
    }

    @Transactional
    public Sale checkout(UUID companyId, UUID cashierId, CreateSaleRequest req) {
        // Idempotent replay (§11.1): a duplicate transaction_uuid returns the prior sale.
        var existing = sales.findByTransactionUuid(req.transactionUuid());
        if (existing.isPresent()) return existing.get();

        Sale sale = new Sale();
        sale.setCompanyId(companyId);
        sale.setStoreId(req.storeId());
        sale.setTerminalId(req.terminalId());
        sale.setShiftId(req.shiftId());
        sale.setCashierId(cashierId);
        sale.setCustomerId(req.customerId());
        sale.setTransactionUuid(req.transactionUuid());
        sale.setTerminalSeq(req.terminalSeq());
        sale.setCatalogVersion(req.catalogVersion());
        sale.setOfflineOrigin(req.offlineOrigin());
        sale.setCreatedBy(cashierId);
        sale.setUpdatedBy(cashierId);

        BigDecimal gross = BigDecimal.ZERO, discount = BigDecimal.ZERO,
                   tax = BigDecimal.ZERO, net = BigDecimal.ZERO;
        int lineNo = 1;
        for (CreateSaleRequest.Line l : req.lines()) {
            BigDecimal lineGross = l.qty().multiply(l.unitPrice());
            BigDecimal lineDisc = nz(l.discountAmount());
            BigDecimal lineTax = nz(l.taxAmount());
            BigDecimal lineNet = lineGross.subtract(lineDisc).add(lineTax).setScale(2, RoundingMode.HALF_UP);

            SaleLine line = new SaleLine();
            line.setLineNo(lineNo++);
            line.setProductId(l.productId());
            line.setBarcodeScanned(l.barcodeScanned());
            line.setUomId(l.uomId());
            line.setQty(l.qty());
            line.setWeight(l.weight());
            line.setUnitPrice(l.unitPrice());
            line.setMrp(l.mrp());
            line.setUnitCost(l.unitCost());
            line.setDiscountAmount(lineDisc);
            line.setTaxCodeId(l.taxCodeId());
            line.setTaxAmount(lineTax);
            line.setLineNet(lineNet);
            line.setBelowMarginFloor(l.belowMarginFloor());
            sale.addLine(line);

            gross = gross.add(lineGross);
            discount = discount.add(lineDisc);
            tax = tax.add(lineTax);
            net = net.add(lineNet);
        }

        BigDecimal rounding = nz(req.roundingAmount());
        BigDecimal payable = net.add(rounding).setScale(2, RoundingMode.HALF_UP);

        // Validate split tenders sum to the payable amount (§4.7).
        BigDecimal tendered = BigDecimal.ZERO;
        for (CreateSaleRequest.Tender t : req.tenders()) {
            SaleTender tender = new SaleTender();
            tender.setTenderType(t.tenderType());
            tender.setAmount(t.amount());
            tender.setReferenceNo(t.referenceNo());
            tender.setProvider(t.provider());
            tender.setIdempotencyKey(t.idempotencyKey());
            sale.addTender(tender);
            tendered = tendered.add(t.amount());
        }
        tendered = tendered.setScale(2, RoundingMode.HALF_UP);
        if (tendered.compareTo(payable) != 0) {
            throw new IllegalArgumentException(
                    "Tender total " + tendered + " does not match payable " + payable);
        }

        sale.setGrossAmount(gross.setScale(2, RoundingMode.HALF_UP));
        sale.setDiscountAmount(discount.setScale(2, RoundingMode.HALF_UP));
        sale.setTaxAmount(tax.setScale(2, RoundingMode.HALF_UP));
        sale.setNetAmount(net.setScale(2, RoundingMode.HALF_UP));
        sale.setRoundingAmount(rounding);
        sale.setPayableAmount(payable);
        sale.setInvoiceNo(sales.nextInvoiceNo(companyId, req.storeId()));
        sale.setStatus("COMPLETED");

        Sale saved = sales.save(sale);

        // Post stock: each sold line is a negative SELLABLE movement (§8.4).
        for (SaleLine line : saved.getLines()) {
            StockMovement m = new StockMovement();
            m.setCompanyId(companyId);
            m.setStoreId(saved.getStoreId());
            m.setProductId(line.getProductId());
            m.setQty(line.getQty().negate());
            m.setUomId(line.getUomId());
            m.setUnitCost(line.getUnitCost());
            m.setStockStatus(StockStatus.SELLABLE);
            m.setMovementType("SALE");
            m.setSourceType("POS_SALE");
            m.setSourceId(saved.getId());
            m.setSourceLineId(line.getId());
            m.setBusinessDate(saved.getBusinessDate());
            m.setPostedBy(cashierId);
            m.setCorrelationId(saved.getId());
            inventory.post(m);
        }
        saved.setInventoryPosted(true);
        return sales.save(saved);
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
