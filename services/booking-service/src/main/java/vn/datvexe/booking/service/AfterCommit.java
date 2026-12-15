package vn.datvexe.booking.service;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Chay thao tac Redis SAU KHI MySQL commit. Neu transaction rollback thi Redis khong bi doi
 * -> Redis khong bao gio "di truoc" nguon su that.
 */
final class AfterCommit {
    private AfterCommit() {}

    static void run(Runnable r) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { r.run(); }
            });
        } else {
            r.run();
        }
    }
}
