package vn.datvexe.realtime.relay;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import vn.datvexe.common.event.Events;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class SeatUpdateBatcherTest {

    @Test
    void nhieu_thay_doi_trong_mot_nhip_duoc_gom_thanh_mot_ban_tin_va_giu_trang_thai_moi_nhat() {
        SimpMessagingTemplate ws = mock(SimpMessagingTemplate.class);
        SeatUpdateBatcher b = new SeatUpdateBatcher(ws);
        for (int i = 0; i < 100; i++) {
            b.add(new Events.SeatMapChanged("e" + i, Instant.now(), 1L, List.of(new Events.SeatState(5, 0, i))));
        }
        b.add(new Events.SeatMapChanged("x", Instant.now(), 1L, List.of(new Events.SeatState(6, 3, 0))));
        b.flush();

        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(ws, times(1)).convertAndSend(eq("/topic/trips/1/seats"), payload.capture());
        var batch = (SeatUpdateBatcher.SeatBatch) payload.getValue();
        assertThat(batch.seats()).hasSize(2);
        assertThat(batch.seats()).contains(new Events.SeatState(5, 0, 99));
        assertThat(b.pendingTrips()).isZero();
    }

    @Test
    void khong_co_thay_doi_thi_khong_gui_gi() {
        SimpMessagingTemplate ws = mock(SimpMessagingTemplate.class);
        new SeatUpdateBatcher(ws).flush();
        verifyNoInteractions(ws);
    }
}
