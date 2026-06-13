//package com.yupi.yupicturebackend.manager.sharding;
//
//import com.baomidou.mybatisplus.extension.toolkit.SqlRunner;
//import com.yupi.cnbluepicture.domain.space.entity.Space;
//import com.yupi.cnbluepicture.domain.space.entity.valueobject.SpaceLevelEnum;
//import com.yupi.cnbluepicture.domain.space.entity.valueobject.SpaceTypeEnum;
//import com.yupi.yupicturebackend.service.SpaceService;
//import jakarta.annotation.PostConstruct;
//import jakarta.annotation.Resource;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.shardingsphere.driver.jdbc.core.connection.ShardingSphereConnection;
//import org.apache.shardingsphere.mode.manager.ContextManager;
//import org.apache.shardingsphere.sharding.api.config.ShardingRuleConfiguration;
//import org.apache.shardingsphere.sharding.api.config.rule.ShardingTableRuleConfiguration;
//import org.apache.shardingsphere.sharding.rule.ShardingRule;
//import org.springframework.stereotype.Component;
//
//import javax.sql.DataSource;
//import java.sql.SQLException;
//import java.util.Collections;
//import java.util.List;
//import java.util.Optional;
//import java.util.Set;
//import java.util.stream.Collectors;
//
//@Component
//@Slf4j
//public class DynamicShardingManager {
//
//    @Resource
//    private DataSource dataSource;
//
//    @Resource
//    private SpaceService spaceService;
//
//    private static final String LOGIC_TABLE_NAME = "picture";
//
//    private static final String DATABASE_NAME = "logic_db"; // 配置文件中的数据库名称
//
//    @PostConstruct
//    public void initialize() {
//        log.info("初始化动态分表配置...");
//        updateShardingTableNodes();
//    }
//
//    /**
//     * 获取所有动态表名，包括初始表 picture 和分表 picture_{spaceId}
//     */
//    private Set<String> fetchAllPictureTableNames() {
//        // 为了测试方便，直接对所有团队空间分表（实际上线改为仅对旗舰版生效）
//        Set<Long> spaceIds = spaceService.lambdaQuery()
//                .eq(Space::getSpaceType, SpaceTypeEnum.TEAM.getValue())
//                .list()
//                .stream()
//                .map(Space::getId)
//                .collect(Collectors.toSet());
//        Set<String> tableNames = spaceIds.stream()
//                .map(spaceId -> LOGIC_TABLE_NAME + "_" + spaceId)
//                .collect(Collectors.toSet());
//        tableNames.add(LOGIC_TABLE_NAME); // 添加初始逻辑表
//        return tableNames;
//    }
//
//    /**
//     * 更新 ShardingSphere 的 actual-data-nodes 动态表名配置
//     */
//    private void updateShardingTableNodes() {
//        Set<String> tableNames = fetchAllPictureTableNames();
//        String newActualDataNodes = tableNames.stream()
//                .map(tableName -> "yu_picture." + tableName) // 确保前缀合法
//                .collect(Collectors.joining(","));
//        log.info("动态分表 actual-data-nodes 配置: {}", newActualDataNodes);
//
//        ContextManager contextManager = getContextManager();
//        ShardingSphereRuleMetaData ruleMetaData = contextManager.getMetaDataContexts()
//                .getMetaData()
//                .getDatabases()
//                .get(DATABASE_NAME)
//                .getRuleMetaData();
//
//        Optional<ShardingRule> shardingRule = ruleMetaData.findSingleRule(ShardingRule.class);
//        if (shardingRule.isPresent()) {
//            ShardingRuleConfiguration ruleConfig = (ShardingRuleConfiguration) shardingRule.get().getConfiguration();
//            List<ShardingTableRuleConfiguration> updatedRules = ruleConfig.getTables()
//                    .stream()
//                    .map(oldTableRule -> {
//                        if (LOGIC_TABLE_NAME.equals(oldTableRule.getLogicTable())) {
//                            ShardingTableRuleConfiguration newTableRuleConfig = new ShardingTableRuleConfiguration(LOGIC_TABLE_NAME, newActualDataNodes);
//                            newTableRuleConfig.setDatabaseShardingStrategy(oldTableRule.getDatabaseShardingStrategy());
//                            newTableRuleConfig.setTableShardingStrategy(oldTableRule.getTableShardingStrategy());
//                            newTableRuleConfig.setKeyGenerateStrategy(oldTableRule.getKeyGenerateStrategy());
//                            newTableRuleConfig.setAuditStrategy(oldTableRule.getAuditStrategy());
//                            return newTableRuleConfig;
//                        }
//                        return oldTableRule;
//                    })
//                    .collect(Collectors.toList());
//            ruleConfig.setTables(updatedRules);
//            contextManager.alterRuleConfiguration(DATABASE_NAME, Collections.singleton(ruleConfig));
//            contextManager.reloadDatabase(DATABASE_NAME);
//            log.info("动态分表规则更新成功！");
//        } else {
//            log.error("未找到 ShardingSphere 的分片规则配置，动态分表更新失败。");
//        }
//    }
//
//    /**
//     * 动态创建空间图片分表
//     * @param space
//     */
//    public void createSpacePictureTable(Space space){
//        // 动态创建分表
//        // 仅为旗舰版团队空间创建分表
//        if (space.getSpaceType() == SpaceTypeEnum.TEAM.getValue() && space.getSpaceLevel() == SpaceLevelEnum.FLAGSHIP.getValue()) {
//            Long spaceId = space.getId();
//            String tableName = "picture_" + spaceId;
//            // 创建新表
//            String createTableSql = "CREATE TABLE " + tableName + " LIKE picture";
//            try {
//                SqlRunner.db().update(createTableSql);
//                // 更新分表
//                updateShardingTableNodes();
//            } catch (Exception e) {
//                log.error("创建图片空间分表失败，空间 id = {}", space.getId());
//            }
//        }
//    }
//
//    /**
//     * 获取 ShardingSphere ContextManager
//     */
//    private ContextManager getContextManager() {
//        try (ShardingSphereConnection connection = dataSource.getConnection().unwrap(ShardingSphereConnection.class)) {
//            return connection.getContextManager();
//        } catch (SQLException e) {
//            throw new RuntimeException("获取 ShardingSphere ContextManager 失败", e);
//        }
//    }
//}



package com.yupi.cnbluepicture.shared.sharding;

import com.baomidou.mybatisplus.extension.toolkit.SqlRunner;
import com.yupi.cnbluepicture.domain.space.entity.Space;
import com.yupi.cnbluepicture.domain.space.valueobject.SpaceLevelEnum;
import com.yupi.cnbluepicture.domain.space.valueobject.SpaceTypeEnum;
import com.yupi.cnbluepicture.application.service.SpaceApplicationService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.shardingsphere.driver.jdbc.core.connection.ShardingSphereConnection;
import org.apache.shardingsphere.infra.metadata.database.ShardingSphereDatabase;
import org.apache.shardingsphere.infra.metadata.database.rule.RuleMetaData;
import org.apache.shardingsphere.mode.manager.ContextManager;
import org.apache.shardingsphere.sharding.api.config.ShardingRuleConfiguration;
import org.apache.shardingsphere.sharding.api.config.rule.ShardingTableRuleConfiguration;
import org.apache.shardingsphere.sharding.rule.ShardingRule;

import javax.sql.DataSource;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 动态分表管理器
 *
 * 功能：
 * 1. 启动时扫描已有旗舰版团队空间；
 * 2. 拼接 picture、picture_{spaceId}；
 * 3. 动态刷新 ShardingSphere actualDataNodes；
 * 4. 新建旗舰版团队空间时，创建物理分表并刷新分片规则。
 */
//@Component
@Slf4j
public class DynamicShardingManager {

    @Resource
    private DataSource dataSource;

    @Resource
    private SpaceApplicationService spaceApplicationService;

    private static final String LOGIC_TABLE_NAME = "picture";

    /**
     * 这个名称必须和 sharding.yaml 里的 dataSources 名称一致
     */
    private static final String DATA_SOURCE_NAME = "yu_picture";

    /**
     * ShardingSphere 默认逻辑库名
     */
    private static final String DATABASE_NAME = "logic_db";

    private static final Pattern PICTURE_TABLE_NAME_PATTERN = Pattern.compile("^picture_\\d+$");

    @PostConstruct
    public void initialize() {
        log.info("初始化动态分表配置...");
        updateShardingTableNodes();
    }

    /**
     * 获取所有图片真实表名，包括 picture 和 picture_{spaceId}
     */
    private Set<String> fetchAllPictureTableNames() {
        Set<Long> spaceIds = spaceApplicationService.lambdaQuery()
                .eq(Space::getSpaceType, SpaceTypeEnum.TEAM.getValue())
                .eq(Space::getSpaceLevel, SpaceLevelEnum.FLAGSHIP.getValue())
                .list()
                .stream()
                .map(Space::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<String> tableNames = spaceIds.stream()
                .map(spaceId -> LOGIC_TABLE_NAME + "_" + spaceId)
                .collect(Collectors.toSet());

        tableNames.add(LOGIC_TABLE_NAME);
        return tableNames;
    }

    /**
     * 更新 ShardingSphere 的 actualDataNodes 动态表名配置
     */
    private void updateShardingTableNodes() {
        Set<String> tableNames = fetchAllPictureTableNames();

        String newActualDataNodes = tableNames.stream()
                .sorted(Comparator.naturalOrder())
                .map(tableName -> DATA_SOURCE_NAME + "." + tableName)
                .collect(Collectors.joining(","));

        log.info("动态分表 actualDataNodes 配置: {}", newActualDataNodes);

        ContextManager contextManager = getContextManager();

        ShardingSphereDatabase database = getDatabase(contextManager, DATABASE_NAME);
        if (database == null) {
            log.error("未找到 ShardingSphere 逻辑库，databaseName = {}", DATABASE_NAME);
            return;
        }

        RuleMetaData ruleMetaData = database.getRuleMetaData();

        Optional<ShardingRule> shardingRule = ruleMetaData.findSingleRule(ShardingRule.class);
        if (!shardingRule.isPresent()) {
            log.error("未找到 ShardingSphere 的分片规则配置，动态分表更新失败");
            return;
        }

        ShardingRuleConfiguration ruleConfig =
                (ShardingRuleConfiguration) shardingRule.get().getConfiguration();

        Collection<ShardingTableRuleConfiguration> oldTableRules = ruleConfig.getTables();

        List<ShardingTableRuleConfiguration> updatedTableRules = oldTableRules.stream()
                .map(oldTableRule -> {
                    if (!LOGIC_TABLE_NAME.equals(oldTableRule.getLogicTable())) {
                        return oldTableRule;
                    }

                    ShardingTableRuleConfiguration newTableRuleConfig =
                            new ShardingTableRuleConfiguration(LOGIC_TABLE_NAME, newActualDataNodes);

                    newTableRuleConfig.setDatabaseShardingStrategy(oldTableRule.getDatabaseShardingStrategy());
                    newTableRuleConfig.setTableShardingStrategy(oldTableRule.getTableShardingStrategy());
                    newTableRuleConfig.setKeyGenerateStrategy(oldTableRule.getKeyGenerateStrategy());
                    newTableRuleConfig.setAuditStrategy(oldTableRule.getAuditStrategy());

                    return newTableRuleConfig;
                })
                .collect(Collectors.toList());

        ruleConfig.setTables(updatedTableRules);

        Collection<?> newRuleConfigurations = Collections.singleton(ruleConfig);

        alterRuleConfiguration(contextManager, DATABASE_NAME, newRuleConfigurations);
        reloadDatabase(contextManager, DATABASE_NAME, database);

        log.info("动态分表规则更新成功，databaseName = {}, actualDataNodes = {}", DATABASE_NAME, newActualDataNodes);
    }

    /**
     * 动态创建空间图片分表
     */
    public void createSpacePictureTable(Space space) {
        if (!needCreatePictureTable(space)) {
            return;
        }

        Long spaceId = space.getId();
        if (spaceId == null) {
            log.warn("创建图片空间分表失败，spaceId 为空，space = {}", space);
            return;
        }

        String tableName = buildPictureTableName(spaceId);

        String createTableSql = String.format(
                "CREATE TABLE IF NOT EXISTS `%s` LIKE `%s`",
                tableName,
                LOGIC_TABLE_NAME
        );

        try {
            log.info("开始创建图片空间分表，spaceId = {}, tableName = {}", spaceId, tableName);

            SqlRunner.db().update(createTableSql);

            updateShardingTableNodes();

            log.info("创建图片空间分表成功，spaceId = {}, tableName = {}", spaceId, tableName);
        } catch (Exception e) {
            log.error("创建图片空间分表失败，spaceId = {}, tableName = {}", spaceId, tableName, e);
            throw new RuntimeException("创建图片空间分表失败", e);
        }
    }

    private boolean needCreatePictureTable(Space space) {
        if (space == null) {
            return false;
        }

        return Objects.equals(space.getSpaceType(), SpaceTypeEnum.TEAM.getValue())
                && Objects.equals(space.getSpaceLevel(), SpaceLevelEnum.FLAGSHIP.getValue());
    }

    private String buildPictureTableName(Long spaceId) {
        if (spaceId == null || spaceId <= 0) {
            throw new IllegalArgumentException("非法的 spaceId: " + spaceId);
        }

        String tableName = LOGIC_TABLE_NAME + "_" + spaceId;

        if (!PICTURE_TABLE_NAME_PATTERN.matcher(tableName).matches()) {
            throw new IllegalArgumentException("非法的图片分表名: " + tableName);
        }

        return tableName;
    }

    /**
     * 获取 ShardingSphere ContextManager
     */
    private ContextManager getContextManager() {
        try (Connection connection = dataSource.getConnection()) {
            ShardingSphereConnection shardingSphereConnection =
                    connection.unwrap(ShardingSphereConnection.class);
            return shardingSphereConnection.getContextManager();
        } catch (SQLException e) {
            throw new RuntimeException("获取 ShardingSphere ContextManager 失败", e);
        }
    }

    /**
     * 兼容不同 ShardingSphere 版本获取 ShardingSphereDatabase
     */
    private ShardingSphereDatabase getDatabase(ContextManager contextManager, String databaseName) {
        Object metaData = contextManager.getMetaDataContexts().getMetaData();

        Object database = tryInvokeObjectMethod(
                metaData,
                "getDatabase",
                new Class<?>[]{String.class},
                databaseName
        );

        if (database instanceof ShardingSphereDatabase) {
            return (ShardingSphereDatabase) database;
        }

        Object databases = tryInvokeObjectMethod(
                metaData,
                "getDatabases",
                new Class<?>[0]
        );

        if (databases instanceof Map<?, ?>) {
            Object value = ((Map<?, ?>) databases).get(databaseName);
            if (value instanceof ShardingSphereDatabase) {
                return (ShardingSphereDatabase) value;
            }

            if (!((Map<?, ?>) databases).isEmpty()) {
                Object firstValue = ((Map<?, ?>) databases).values().iterator().next();
                if (firstValue instanceof ShardingSphereDatabase) {
                    log.warn("未找到指定逻辑库 {}，使用第一个逻辑库代替", databaseName);
                    return (ShardingSphereDatabase) firstValue;
                }
            }
        }

        throw new RuntimeException("未找到 ShardingSphere 逻辑库，databaseName = " + databaseName);
    }

    /**
     * 兼容不同 ShardingSphere 版本刷新规则配置
     */
    private void alterRuleConfiguration(ContextManager contextManager,
                                        String databaseName,
                                        Collection<?> ruleConfigurations) {
        boolean success = tryInvokeVoidMethod(
                contextManager,
                "alterRuleConfiguration",
                new Class<?>[]{String.class, Collection.class},
                databaseName,
                ruleConfigurations
        );

        if (success) {
            return;
        }

        throw new RuntimeException("当前 ShardingSphere ContextManager 不支持 alterRuleConfiguration(String, Collection) 方法");
    }

    /**
     * 兼容不同 ShardingSphere 版本 reloadDatabase
     */
    private void reloadDatabase(ContextManager contextManager,
                                String databaseName,
                                ShardingSphereDatabase database) {
        boolean success = tryInvokeVoidMethod(
                contextManager,
                "reloadDatabase",
                new Class<?>[]{String.class},
                databaseName
        );

        if (success) {
            return;
        }

        success = tryInvokeVoidMethod(
                contextManager,
                "reloadDatabase",
                new Class<?>[]{ShardingSphereDatabase.class},
                database
        );

        if (success) {
            return;
        }

        throw new RuntimeException("当前 ShardingSphere ContextManager 不支持 reloadDatabase 方法");
    }

    private Object tryInvokeObjectMethod(Object target,
                                         String methodName,
                                         Class<?>[] parameterTypes,
                                         Object... args) {
        if (target == null) {
            return null;
        }

        try {
            Method method = target.getClass().getMethod(methodName, parameterTypes);
            method.setAccessible(true);
            return method.invoke(target, args);
        } catch (NoSuchMethodException e) {
            return null;
        } catch (Exception e) {
            throw new RuntimeException("调用 ShardingSphere 方法失败：" + methodName, e);
        }
    }

    private boolean tryInvokeVoidMethod(Object target,
                                        String methodName,
                                        Class<?>[] parameterTypes,
                                        Object... args) {
        if (target == null) {
            return false;
        }

        try {
            Method method = target.getClass().getMethod(methodName, parameterTypes);
            method.setAccessible(true);
            method.invoke(target, args);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        } catch (Exception e) {
            throw new RuntimeException("调用 ShardingSphere 方法失败：" + methodName, e);
        }
    }
}