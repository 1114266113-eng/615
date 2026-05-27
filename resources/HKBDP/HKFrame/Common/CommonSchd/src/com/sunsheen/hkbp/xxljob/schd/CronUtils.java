package com.sunsheen.hkbp.xxljob.schd;

import com.cronutils.model.Cron;
import com.cronutils.model.CronType;
import com.cronutils.model.definition.CronDefinitionBuilder;
import com.cronutils.model.time.ExecutionTime;
import com.cronutils.parser.CronParser;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * CronUtils
 *
 * @author: wugz
 * @date: 2025/3/11
 */
public final class CronUtils  {
  private CronUtils() {
  }

  /**
   * 返回下一次执行时间
   *
   * @param cronExpression
   * @return
   */
  public static LocalDateTime getNextExecution(String cronExpression, ZonedDateTime prevExecTime) {
    return getNextExecutions(cronExpression, 1, prevExecTime).stream().findFirst().orElse(null);
  }

  /**
   * 返回后续 count 次执行时间
   *
   * @param cronExpression
   * @param count
   * @param prevExecTime
   * @return
   */
  public static List<LocalDateTime> getNextExecutions(String cronExpression, int count, ZonedDateTime prevExecTime) {
    CronParser parser = new CronParser(CronDefinitionBuilder.instanceDefinitionFor(CronType.SPRING));
    Cron quartzCron = parser.parse(cronExpression);
    ExecutionTime executionTime = ExecutionTime.forCron(quartzCron);

    List<LocalDateTime> nextExecutions = new ArrayList<>();
    ZonedDateTime nextExecution = null != prevExecTime ? prevExecTime : ZonedDateTime.now();

    for (int i = 0; i < count; i++) {
      nextExecution = executionTime.nextExecution(nextExecution).orElse(null);
      if (nextExecution != null) {
        nextExecutions.add(nextExecution.toLocalDateTime());
      } else {
        break;
      }
    }

    return nextExecutions;
  }
}
