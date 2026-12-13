package com.library.service;

import com.library.exception.BusinessRuleException;
import com.library.exception.EntityNotFoundException;
import com.library.model.BookCopy;
import com.library.model.Branch;
import com.library.model.TransferRecord;
import com.library.repository.CopyRepository;
import com.library.repository.Repository;
import com.library.util.IdGenerator;

import java.util.List;
import java.util.logging.Logger;

/** Moves copies between branches in two steps: dispatch (IN_TRANSIT) and receive (AVAILABLE at the destination). */
public class TransferService {
    private static final Logger LOG = Logger.getLogger(TransferService.class.getName());

    private final Repository<String, Branch> branches;
    private final CopyRepository copies;
    private final Repository<String, TransferRecord> transfers;
    private final ReservationService reservationService;

    public TransferService(Repository<String, Branch> branches, CopyRepository copies,
                           Repository<String, TransferRecord> transfers, ReservationService reservationService) {
        this.branches = branches;
        this.copies = copies;
        this.transfers = transfers;
        this.reservationService = reservationService;
    }

    public synchronized TransferRecord initiateTransfer(String copyId, String toBranchId) {
        BookCopy copy = copies.findById(copyId).orElseThrow(() -> new EntityNotFoundException("Copy", copyId));
        if (!branches.exists(toBranchId)) {
            throw new EntityNotFoundException("Branch", toBranchId);
        }
        if (copy.getBranchId().equals(toBranchId)) {
            throw new BusinessRuleException("Copy " + copyId + " is already at branch " + toBranchId);
        }
        String from = copy.getBranchId();
        copy.markInTransit(); // throws unless the copy is on the shelf
        copies.save(copy);
        TransferRecord record = new TransferRecord(IdGenerator.next("TRF"), copyId, from, toBranchId);
        transfers.save(record);
        LOG.info(() -> "Transfer dispatched: " + record);
        return record;
    }

    public synchronized TransferRecord completeTransfer(String transferId) {
        TransferRecord record = transfers.findById(transferId)
                .orElseThrow(() -> new EntityNotFoundException("Transfer", transferId));
        if (record.getStatus() == TransferRecord.Status.COMPLETED) {
            throw new BusinessRuleException("Transfer " + transferId + " is already completed");
        }
        BookCopy copy = copies.findById(record.getCopyId()).orElseThrow();
        copy.arriveAt(record.getToBranchId());
        copies.save(copy);
        record.complete();
        transfers.save(record);
        LOG.info(() -> "Transfer completed: " + record);
        reservationService.offerCopy(copy); // arrival may satisfy a waiting reservation
        return record;
    }

    /** Dispatch and receive in one call (useful when the courier step is not modelled). */
    public TransferRecord transfer(String copyId, String toBranchId) {
        return completeTransfer(initiateTransfer(copyId, toBranchId).getTransferId());
    }

    public List<TransferRecord> getTransfers() {
        return transfers.findAll();
    }
}
