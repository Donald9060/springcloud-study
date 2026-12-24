CREATE DATABASE IF NOT EXISTS `cloud_user`;
USE `cloud_user`;

DROP TABLE IF EXISTS `t_user`;

CREATE TABLE `t_user` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户 id',
  `username` VARCHAR(20)                 COMMENT '收件人',
  `address` VARCHAR(255)                 COMMENT '地址'
);

INSERT INTO `t_user` VALUES (1, '张三', '湖南省衡阳市');
INSERT INTO `t_user` VALUES (2, '李四', '陕西省西安市');
INSERT INTO `t_user` VALUES (3, '王五', '湖北省十堰市');
INSERT INTO `t_user` VALUES (4, '老六', '天津市');
INSERT INTO `t_user` VALUES (5, '田七', '辽宁省沈阳市大东区');
INSERT INTO `t_user` VALUES (6, '周八', '山东省青岛市');
