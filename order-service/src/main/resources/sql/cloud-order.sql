CREATE DATABASE IF NOT EXISTS `cloud_order`;
USE `cloud_order`;

DROP TABLE IF EXISTS `t_order`;

CREATE TABLE `t_order` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '订单 id',
  `user_id` BIGINT NOT NULL              COMMENT '用户 id',
  `name` VARCHAR(40)                     COMMENT '商品名称',
  `price` DECIMAL(10, 2) NOT NULL        COMMENT '商品价格',
  `num` INT NULL DEFAULT 0               COMMENT '商品数量'
);

INSERT INTO `t_order` VALUES (NULL, 1, 'Apple 苹果 iPhone 12', 6999.00, 1);
INSERT INTO `t_order` VALUES (NULL, 2, '雅迪 yadea 新国标电动车', 2099.00, 1);
INSERT INTO `t_order` VALUES (NULL, 3, '骆驼 (CAMEL) 休闲运动鞋女', 439.00, 1);
INSERT INTO `t_order` VALUES (NULL, 4, '小米 10 双模 5G 骁龙 865', 3599.00, 1);
INSERT INTO `t_order` VALUES (NULL, 5, 'OPPO Reno3 Pro 双模 5G 视频双防抖', 2999.00, 1);
INSERT INTO `t_order` VALUES (NULL, 6, '美的 (Midea) 新能效 冷静星 II', 5449.00, 1);
INSERT INTO `t_order` VALUES (NULL, 2, '西昊/SIHOO 人体工学电脑椅子', 799.00, 1);
INSERT INTO `t_order` VALUES (NULL, 3, '梵班 (FAMDBANN) 休闲男鞋', 319.00, 1);
