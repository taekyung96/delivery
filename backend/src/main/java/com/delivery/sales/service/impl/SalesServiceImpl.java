package com.delivery.sales.service.impl;

import com.delivery.audit.entity.OwnerDownloadType;
import com.delivery.audit.service.OwnerDownloadLogService;
import com.delivery.global.config.ClockConfig;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.util.ExcelUtils;
import com.delivery.sales.mapper.SalesMapper;
import com.delivery.sales.service.SalesService;
import com.delivery.sales.vo.SalesDailyRowVo;
import com.delivery.sales.vo.SalesHomeResponseVo;
import com.delivery.sales.vo.SalesHourRowVo;
import com.delivery.sales.vo.SalesMenuRowVo;
import com.delivery.sales.vo.SalesReportResponseVo;
import com.delivery.sales.vo.SalesSettlementResponseVo;
import com.delivery.sales.vo.SalesTotalRowVo;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreDetailResponseVo;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 매출·정산 조회 구현. 저장하는 값 없이 주문에서 계산한다.
 */
@Service
@EnableConfigurationProperties(SettlementProperties.class)
public class SalesServiceImpl implements SalesService {

    private static final int MAX_DAYS = 31;
    private static final int SETTLEMENT_WEEKS = 12;

    private final SalesMapper salesMapper;
    private final StoreService storeService;
    private final Clock clock;
    private final SettlementProperties settlementProperties;
    private final SettlementCalculator settlementCalculator;
    private final OwnerDownloadLogService downloadLogService;

    public SalesServiceImpl(SalesMapper salesMapper, StoreService storeService, Clock clock,
            SettlementProperties settlementProperties, OwnerDownloadLogService downloadLogService) {
        this.salesMapper = salesMapper;
        this.storeService = storeService;
        this.clock = clock;
        this.settlementProperties = settlementProperties;
        this.settlementCalculator = new SettlementCalculator(settlementProperties);
        this.downloadLogService = downloadLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public SalesHomeResponseVo findHome(Long ownerUserId) {
        Long storeId = storeIdOf(ownerUserId);
        LocalDateTime now = now();
        LocalDate today = now.toLocalDate();

        SalesTotalRowVo todayTotal = sum(storeId, startOfDay(today), startOfDay(today.plusDays(1)));
        SalesTotalRowVo lastWeek = sum(storeId, startOfDay(today.minusWeeks(1)), at(now.minusWeeks(1)));

        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate lastMonthStart = monthStart.minusMonths(1);
        SalesTotalRowVo month = sum(storeId, startOfDay(monthStart), startOfDay(monthStart.plusMonths(1)));
        // 지난달에 같은 날짜가 없으면 지난달 끝까지 센다
        OffsetDateTime lastMonthEnd = today.getDayOfMonth() > lastMonthStart.lengthOfMonth()
                ? startOfDay(monthStart)
                : at(now.minusMonths(1));
        SalesTotalRowVo lastMonth = sum(storeId, startOfDay(lastMonthStart), lastMonthEnd);

        LocalDate nextWeek = SettlementCalculator.nextWeekStart(today);
        SalesTotalRowVo nextTotal = sum(storeId, startOfDay(nextWeek), startOfDay(nextWeek.plusWeeks(1)));
        SalesSettlementResponseVo.Week next = settlementCalculator.week(nextWeek, nextTotal.count(),
                nextTotal.amount(), today);

        return new SalesHomeResponseVo(today,
                new SalesHomeResponseVo.Today(todayTotal.amount(), todayTotal.count(),
                        SalesMath.average(todayTotal.amount(), todayTotal.count()),
                        SalesMath.changeRate(todayTotal.amount(), lastWeek.amount())),
                new SalesHomeResponseVo.Month(month.amount(),
                        SalesMath.changeRate(month.amount(), lastMonth.amount())),
                new SalesHomeResponseVo.NextSettlement(next.settlementAmount(), next.payDate()));
    }

    @Override
    @Transactional(readOnly = true)
    public SalesReportResponseVo findReport(Long ownerUserId, LocalDate from, LocalDate to) {
        LocalDateTime now = now();
        LocalDate today = now.toLocalDate();
        if (from == null && to == null) {
            from = today.minusDays(6);
            to = today;
        }
        if (from == null || to == null || from.isAfter(to) || ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "기간은 31일까지 고를 수 있어요");
        }
        Long storeId = storeIdOf(ownerUserId);
        int length = (int) ChronoUnit.DAYS.between(from, to) + 1;
        OffsetDateTime start = startOfDay(from);
        OffsetDateTime end = startOfDay(to.plusDays(1));
        LocalDate last = to;

        Map<LocalDate, SalesDailyRowVo> sales = byDate(salesMapper.findDailySales(storeId, start, end));
        Map<LocalDate, SalesDailyRowVo> rejected = byDate(salesMapper.findDailyRejected(storeId, start, end));
        long max = sales.values().stream().mapToLong(SalesDailyRowVo::amount).max().orElse(0);
        List<SalesReportResponseVo.Day> days = from.datesUntil(last.plusDays(1))
                .map(date -> {
                    SalesDailyRowVo row = sales.get(date);
                    long amount = row == null ? 0 : row.amount();
                    long count = row == null ? 0 : row.count();
                    return new SalesReportResponseVo.Day(date, amount, count, SalesMath.average(amount, count),
                            rejected.containsKey(date) ? rejected.get(date).count() : 0,
                            SettlementCalculator.isPayDay(date), SalesMath.level(amount, max));
                })
                .toList();

        // 앞 기간은 같은 길이. 조회 기간에 오늘이 있으면 앞 기간도 지금과 같은 시각까지만 센다
        OffsetDateTime previousStart = startOfDay(from.minusDays(length));
        boolean includesToday = !today.isBefore(from) && !today.isAfter(to);
        OffsetDateTime previousEnd = includesToday ? at(now.minusDays(length)) : start;
        SalesReportResponseVo.Summary summary = summary(
                new SalesTotalRowVo(days.stream().mapToLong(SalesReportResponseVo.Day::count).sum(),
                        days.stream().mapToLong(SalesReportResponseVo.Day::amount).sum()),
                days.stream().mapToLong(SalesReportResponseVo.Day::rejectedCount).sum());
        SalesReportResponseVo.Summary previous = summary(sum(storeId, previousStart, previousEnd),
                salesMapper.countRejected(storeId, previousStart, previousEnd));
        SalesReportResponseVo.Change change = new SalesReportResponseVo.Change(
                SalesMath.changeRate(summary.amount(), previous.amount()),
                SalesMath.changeRate(summary.count(), previous.count()),
                SalesMath.changeRate(summary.average(), previous.average()),
                SalesMath.changeRate(summary.rejectedCount(), previous.rejectedCount()));

        return new SalesReportResponseVo(today, from, to, summary, previous, change, days,
                from.equals(to) ? hours(storeId, start, end) : List.of(), menus(storeId, start, end));
    }

    @Override
    @Transactional(readOnly = true)
    public SalesSettlementResponseVo findSettlements(Long ownerUserId) {
        Long storeId = storeIdOf(ownerUserId);
        LocalDate today = now().toLocalDate();
        LocalDate thisWeek = SettlementCalculator.weekStart(today);
        LocalDate oldest = thisWeek.minusWeeks(SETTLEMENT_WEEKS - 1L);

        Map<LocalDate, List<SalesDailyRowVo>> byWeek = salesMapper
                .findDailySales(storeId, startOfDay(oldest), startOfDay(thisWeek.plusWeeks(1)))
                .stream()
                .collect(Collectors.groupingBy(row -> SettlementCalculator.weekStart(row.salesDate())));
        Function<LocalDate, SalesSettlementResponseVo.Week> week = start -> {
            List<SalesDailyRowVo> rows = byWeek.getOrDefault(start, List.of());
            return settlementCalculator.week(start, rows.stream().mapToLong(SalesDailyRowVo::count).sum(),
                    rows.stream().mapToLong(SalesDailyRowVo::amount).sum(), today);
        };

        OffsetDateTime firstSaleAt = salesMapper.findFirstSaleAt(storeId);
        List<SalesSettlementResponseVo.Week> settlements = new ArrayList<>();
        if (firstSaleAt != null) {
            LocalDate firstWeek = SettlementCalculator.weekStart(
                    firstSaleAt.atZoneSameInstant(ClockConfig.SERVICE_ZONE).toLocalDate());
            for (LocalDate start = thisWeek; !start.isBefore(oldest) && !start.isBefore(firstWeek);
                    start = start.minusWeeks(1)) {
                settlements.add(week.apply(start));
            }
        }
        return new SalesSettlementResponseVo(week.apply(SettlementCalculator.nextWeekStart(today)),
                new SalesSettlementResponseVo.Rules(settlementProperties.brokerageFeePercent(),
                        settlementProperties.paymentFeePercent()),
                settlements);
    }

    @Override
    @Transactional
    public byte[] downloadReport(Long ownerUserId, LocalDate from, LocalDate to) {
        SalesReportResponseVo report = findReport(ownerUserId, from, to);
        boolean oneDay = !report.hours().isEmpty();
        List<? extends List<?>> rows = oneDay
                ? report.hours().stream()
                        .map(hour -> List.of(hour.hour() + "시", hour.count(), hour.amount()))
                        .toList()
                : report.days().stream()
                        .map(day -> Arrays.asList(day.date(), day.count(), day.amount(), day.average(),
                                day.rejectedCount()))
                        .toList();
        downloadLogService.record(ownerUserId, OwnerDownloadType.SALES,
                "기간 " + report.from() + " ~ " + report.to(), rows.size());
        return ExcelUtils.write("매출 현황",
                oneDay ? List.of("시간", "주문", "매출") : List.of("날짜", "주문", "매출", "주문당 평균", "거절"), rows);
    }

    @Override
    @Transactional
    public byte[] downloadSettlements(Long ownerUserId) {
        List<List<Object>> rows = findSettlements(ownerUserId).settlements().stream()
                .map(week -> List.<Object>of(week.from(), week.to(), week.orderCount(), week.salesAmount(),
                        -week.brokerageFee(), -week.paymentFee(), week.settlementAmount(), week.payDate(),
                        week.statusLabel()))
                .toList();
        downloadLogService.record(ownerUserId, OwnerDownloadType.SETTLEMENT, "최근 " + SETTLEMENT_WEEKS + "주",
                rows.size());
        return ExcelUtils.write("정산 내역", List.of("매출 시작일", "매출 종료일", "주문", "매출", "중개 수수료", "결제 수수료",
                "정산 금액", "정산일", "상태"), rows);
    }

    /** 가게가 없으면 어떤 주문과도 맞지 않는 0을 써서 빈 결과를 만든다. */
    private Long storeIdOf(Long ownerUserId) {
        return storeService.findMyStore(ownerUserId).map(StoreDetailResponseVo::storeId).orElse(0L);
    }

    private SalesTotalRowVo sum(Long storeId, OffsetDateTime from, OffsetDateTime to) {
        return salesMapper.sumSales(storeId, from, to);
    }

    private static SalesReportResponseVo.Summary summary(SalesTotalRowVo total, long rejectedCount) {
        return new SalesReportResponseVo.Summary(total.amount(), total.count(),
                SalesMath.average(total.amount(), total.count()), rejectedCount);
    }

    private List<SalesReportResponseVo.Hour> hours(Long storeId, OffsetDateTime from, OffsetDateTime to) {
        Map<Integer, SalesHourRowVo> rows = salesMapper.findHourlySales(storeId, from, to).stream()
                .collect(Collectors.toMap(SalesHourRowVo::hour, Function.identity()));
        return IntStream.range(0, 24)
                .mapToObj(hour -> {
                    SalesHourRowVo row = rows.get(hour);
                    return new SalesReportResponseVo.Hour(hour, row == null ? 0 : row.amount(),
                            row == null ? 0 : row.count());
                })
                .toList();
    }

    private List<SalesReportResponseVo.Menu> menus(Long storeId, OffsetDateTime from, OffsetDateTime to) {
        List<SalesMenuRowVo> rows = salesMapper.findTopMenus(storeId, from, to);
        long top = rows.isEmpty() ? 0 : rows.get(0).amount();
        return rows.stream()
                .map(row -> new SalesReportResponseVo.Menu(row.menuId(), row.menuName(), row.quantity(),
                        row.amount(), top == 0 ? 0 : (int) Math.round(row.amount() * 100.0 / top)))
                .toList();
    }

    private static Map<LocalDate, SalesDailyRowVo> byDate(List<SalesDailyRowVo> rows) {
        return rows.stream().collect(Collectors.toMap(SalesDailyRowVo::salesDate, Function.identity()));
    }

    /** 지금 시각의 서울 달력 값. */
    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ClockConfig.SERVICE_ZONE);
    }

    private static OffsetDateTime startOfDay(LocalDate date) {
        return at(date.atStartOfDay());
    }

    private static OffsetDateTime at(LocalDateTime dateTime) {
        return dateTime.atZone(ClockConfig.SERVICE_ZONE).toOffsetDateTime();
    }
}
