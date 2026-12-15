package vn.datvexe.booking.inventory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Kiem chung chong ban trung tren Redis THAT (Testcontainers):
 * 500 luong cung luc giu cung 1 ghe -> dung 1 luong thanh cong.
 */
@Testcontainers(disabledWithoutDocker = true)
class SeatHoldStoreConcurrencyTest {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379);

    static SeatHoldStore store;
    static StringRedisTemplate template;

    @BeforeAll
    static void setUp() {
        var cf = new LettuceConnectionFactory(new RedisStandaloneConfiguration(redis.getHost(), redis.getMappedPort(6379)));
        cf.afterPropertiesSet();
        template = new StringRedisTemplate(cf);
        template.afterPropertiesSet();
        store = new SeatHoldStore(template);
    }

    @BeforeEach
    void flush() { template.getConnectionFactory().getConnection().serverCommands().flushAll(); }

    @Test
    void nam_tram_nguoi_cung_dat_mot_ghe_chi_mot_nguoi_thanh_cong() throws Exception {
        int threads = 500;
        long mask = SegmentMask.of(0, 4);
        ExecutorService pool = Executors.newFixedThreadPool(64);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger success = new AtomicInteger();
        List<Future<?>> fs = new java.util.ArrayList<>();
        for (int i = 0; i < threads; i++) {
            fs.add(pool.submit(() -> {
                start.await();
                if (store.hold(1L, List.of(7), mask, UUID.randomUUID().toString(), Duration.ofMinutes(10)) == null) {
                    success.incrementAndGet();
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : fs) f.get(30, TimeUnit.SECONDS);
        pool.shutdown();
        assertThat(success.get()).isEqualTo(1);
    }

    @Test
    void cung_mot_ghe_ban_duoc_cho_hai_chang_khong_giao_nhau() {
        assertThat(store.hold(2L, List.of(1), SegmentMask.of(0, 2), "a", Duration.ofMinutes(10))).isNull();
        assertThat(store.hold(2L, List.of(1), SegmentMask.of(2, 4), "b", Duration.ofMinutes(10))).isNull();
        assertThat(store.hold(2L, List.of(1), SegmentMask.of(1, 3), "c", Duration.ofMinutes(10))).isEqualTo(1);
    }

    @Test
    void giu_nhieu_ghe_la_tat_ca_hoac_khong_co_ghe_nao() {
        assertThat(store.hold(3L, List.of(5), SegmentMask.of(0, 1), "x", Duration.ofMinutes(10))).isNull();
        assertThat(store.hold(3L, List.of(4, 5, 6), SegmentMask.of(0, 1), "y", Duration.ofMinutes(10))).isEqualTo(5);
        // ghe 4 va 6 khong bi giu do don "y" that bai
        var snap = store.snapshot(3L, List.of(4, 6));
        assertThat(snap).allMatch(s -> s.heldMask() == 0);
    }

    @Test
    void hold_het_han_thi_ghe_tu_trong_lai() throws Exception {
        assertThat(store.hold(4L, List.of(1), SegmentMask.of(0, 1), "a", Duration.ofSeconds(1))).isNull();
        Thread.sleep(1500);
        assertThat(store.hold(4L, List.of(1), SegmentMask.of(0, 1), "b", Duration.ofMinutes(10))).isNull();
    }

    @Test
    void chot_ban_va_huy_ve_cap_nhat_sold_mask() {
        long m = SegmentMask.of(1, 3);
        store.hold(5L, List.of(2), m, "h", Duration.ofMinutes(10));
        assertThat(store.confirmCheck(5L, List.of(2), m, "h")).isNull();
        store.finalizeSale(5L, List.of(2), m, "h");
        assertThat(store.snapshot(5L, List.of(2)).get(0).soldMask()).isEqualTo(m);
        assertThat(store.snapshot(5L, List.of(2)).get(0).heldMask()).isZero();
        store.unsell(5L, List.of(2), m);
        assertThat(store.snapshot(5L, List.of(2)).get(0).soldMask()).isZero();
    }
}
