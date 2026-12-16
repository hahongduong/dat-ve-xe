package vn.datvexe.trip.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.datvexe.common.web.ApiException;
import vn.datvexe.trip.api.Dtos.*;
import vn.datvexe.trip.domain.Model.Driver;
import vn.datvexe.trip.domain.Repositories.DriverRepo;
import vn.datvexe.trip.service.DocumentService;
import vn.datvexe.trip.service.FleetService;

/**
 * API NOI BO cho user-service (Feign qua Eureka). Gateway chi dinh tuyen /api/** nen /internal/** khong lo ra ngoai.
 */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalController {
    private final FleetService fleet;
    private final DriverRepo drivers;
    private final DocumentService documents;

    /** Dang ky tai xe: tao ho so (GPLX) + xe dau tien, kiem tra hang GPLX du cho so cho cua xe. */
    @PostMapping("/drivers")
    public IdView register(@Valid @RequestBody NewDriver in) { return new IdView(fleet.register(in)); }

    /** Quan tri vien duyet / khoa tai khoan tai xe -> dong bo trang thai ho so. */
    @PostMapping("/drivers/by-user/{userId}/status")
    @Transactional
    public IdView status(@PathVariable long userId, @Valid @RequestBody StatusInput in) {
        Driver d = drivers.findByUserId(userId).orElseThrow(() -> ApiException.notFound("Hồ sơ tài xế"));
        if (Driver.ACTIVE.equals(in.status())) documents.requireLicensePhotos(d.getId());
        d.setStatus(in.status());
        return new IdView(d.getId());
    }
}
