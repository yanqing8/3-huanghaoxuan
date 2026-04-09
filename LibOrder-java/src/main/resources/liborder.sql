-- MySQL dump 10.13  Distrib 5.7.44, for Linux (x86_64)
--
-- Host: localhost    Database: liborder
-- ------------------------------------------------------
-- Server version	5.7.44-log

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `liborder`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `liborder` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */;

USE `liborder`;

--
-- Table structure for table `ax_admin`
--

DROP TABLE IF EXISTS `ax_admin`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_admin` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pid` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'A00',
  `admin_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `admin_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `admin_phone` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `admin_status` int(11) NOT NULL DEFAULT '1',
  `admin_login_cnt` int(11) NOT NULL DEFAULT '0',
  `admin_login_time` bigint(20) NOT NULL DEFAULT '0',
  `admin_type` int(11) NOT NULL DEFAULT '0',
  `admin_token` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `admin_token_time` bigint(20) NOT NULL DEFAULT '0',
  `admin_add_time` bigint(20) NOT NULL DEFAULT '0',
  `admin_edit_time` bigint(20) NOT NULL DEFAULT '0',
  `admin_add_ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `admin_edit_ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_pid` (`pid`),
  KEY `idx_token` (`admin_token`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_admin`
--

LOCK TABLES `ax_admin` WRITE;
/*!40000 ALTER TABLE `ax_admin` DISABLE KEYS */;
INSERT INTO `ax_admin` (`id`, `pid`, `admin_id`, `admin_name`, `admin_phone`, `admin_status`, `admin_login_cnt`, `admin_login_time`, `admin_type`, `admin_token`, `admin_token_time`, `admin_add_time`, `admin_edit_time`, `admin_add_ip`, `admin_edit_ip`) VALUES ('20260408134009602','A00','20260408134009602','系统管理员','13900000000',1,14,1775640699774,1,'nMGjz3CxolLxoiECVGm3UyxaB0235cWO',1775640699774,1775626809602,1775626809602,NULL,NULL);
/*!40000 ALTER TABLE `ax_admin` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_audit_log`
--

DROP TABLE IF EXISTS `ax_audit_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_audit_log` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `log_time` bigint(20) NOT NULL,
  `log_operator` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `log_role` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'admin/merchant',
  `log_module` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `log_action` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `log_ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `log_result` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT '成功',
  PRIMARY KEY (`id`),
  KEY `idx_time` (`log_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_audit_log`
--

LOCK TABLES `ax_audit_log` WRITE;
/*!40000 ALTER TABLE `ax_audit_log` DISABLE KEYS */;
INSERT INTO `ax_audit_log` (`id`, `log_time`, `log_operator`, `log_role`, `log_module`, `log_action`, `log_ip`, `log_result`) VALUES ('202604091817476270003',1775729867627,'xuehai','merchant','店铺设置','保存店铺信息','127.0.0.1','成功'),('202604091819156950005',1775729955696,'xuehai','merchant','自习室','新建自习室「雅致自习室」','127.0.0.1','成功'),('202604091847400170002',1775731660018,'xuehai','merchant','店铺设置','保存店铺信息','192.168.1.3','成功'),('202604091852029720001',1775731922972,'xuehai','merchant','店铺设置','保存店铺信息','192.168.1.3','成功'),('202604092136360610002',1775741796061,'admin','admin','商家管理','创建商家「哈哈书院」','192.168.1.3','成功');
/*!40000 ALTER TABLE `ax_audit_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_merchant`
--

DROP TABLE IF EXISTS `ax_merchant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_merchant` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `merchant_name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商家名称',
  `merchant_account` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '登录账号',
  `merchant_password` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'BCrypt密码',
  `merchant_contact` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '联系人',
  `merchant_phone` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机',
  `merchant_remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `merchant_status` int(11) NOT NULL DEFAULT '1' COMMENT '1=正常 0=冻结',
  `must_change_pwd` int(11) NOT NULL DEFAULT '1' COMMENT '首次登录改密',
  `merchant_add_time` bigint(20) NOT NULL DEFAULT '0',
  `merchant_edit_time` bigint(20) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_account` (`merchant_account`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_merchant`
--

LOCK TABLES `ax_merchant` WRITE;
/*!40000 ALTER TABLE `ax_merchant` DISABLE KEYS */;
INSERT INTO `ax_merchant` (`id`, `merchant_name`, `merchant_account`, `merchant_password`, `merchant_contact`, `merchant_phone`, `merchant_remark`, `merchant_status`, `must_change_pwd`, `merchant_add_time`, `merchant_edit_time`) VALUES ('202604092136359530001','哈哈书院','haha','$2a$10$OOtvm0hynaEN.pZS/DzwZ.vRDk/uvMcpg7hjNMcuk00kGLFI6eB26','刘伯温','110','哈哈',1,0,1775741796046,1775741828442),('M20260409001','学海书院','xuehai','$2a$10$LpzmuMupH6fzc52Kp5uzU.cFgChFMc9ogaawBKA9j8efw/8vndvUe','张三','13800001111','测试商家',1,0,1775729649181,1775729649181);
/*!40000 ALTER TABLE `ax_merchant` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_news`
--

DROP TABLE IF EXISTS `ax_news`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_news` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pid` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'A00',
  `news_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `news_admin_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `news_type` int(11) NOT NULL DEFAULT '0',
  `news_title` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `news_desc` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `news_url` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `news_status` int(11) NOT NULL DEFAULT '1',
  `news_cate_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `news_cate_name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `news_order` int(11) NOT NULL DEFAULT '9999',
  `news_home` int(11) NOT NULL DEFAULT '9999',
  `news_content` json DEFAULT NULL,
  `news_view_cnt` int(11) NOT NULL DEFAULT '0',
  `news_fav_cnt` int(11) NOT NULL DEFAULT '0',
  `news_comment_cnt` int(11) NOT NULL DEFAULT '0',
  `news_like_cnt` int(11) NOT NULL DEFAULT '0',
  `news_pic` json DEFAULT NULL,
  `news_add_time` bigint(20) NOT NULL DEFAULT '0',
  `news_edit_time` bigint(20) NOT NULL DEFAULT '0',
  `news_add_ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `news_edit_ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_pid_status` (`pid`,`news_status`),
  KEY `idx_pid_cate` (`pid`,`news_cate_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_news`
--

LOCK TABLES `ax_news` WRITE;
/*!40000 ALTER TABLE `ax_news` DISABLE KEYS */;
INSERT INTO `ax_news` (`id`, `pid`, `news_id`, `news_admin_id`, `news_type`, `news_title`, `news_desc`, `news_url`, `news_status`, `news_cate_id`, `news_cate_name`, `news_order`, `news_home`, `news_content`, `news_view_cnt`, `news_fav_cnt`, `news_comment_cnt`, `news_like_cnt`, `news_pic`, `news_add_time`, `news_edit_time`, `news_add_ip`, `news_edit_ip`) VALUES ('202604091814091920001','A00','202604091814091920001','1',0,'本馆动态标题1','本馆动态简介1',NULL,1,'1','本馆动态',9999,9999,'[{\"val\": \"本馆动态内容1\", \"type\": \"text\"}]',0,0,0,0,'[\"/images/default_cover_pic.gif\"]',1775729649198,1775729649198,NULL,NULL),('202604091814092020002','A00','202604091814092020002','1',0,'服务指南标题1','服务指南简介1',NULL,1,'4','服务指南',9999,9999,'[{\"val\": \"服务指南内容1\", \"type\": \"text\"}]',0,0,0,0,'[\"/images/default_cover_pic.gif\"]',1775729649202,1775729649202,NULL,NULL);
/*!40000 ALTER TABLE `ax_news` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_setup`
--

DROP TABLE IF EXISTS `ax_setup`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_setup` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pid` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'A00',
  `setup_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `setup_name` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `setup_about` text COLLATE utf8mb4_unicode_ci,
  `setup_about_pic` json DEFAULT NULL,
  `setup_service_pic` json DEFAULT NULL,
  `setup_office_pic` json DEFAULT NULL,
  `setup_address` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `setup_phone` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `setup_add_time` bigint(20) NOT NULL DEFAULT '0',
  `setup_edit_time` bigint(20) NOT NULL DEFAULT '0',
  `setup_add_ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `setup_edit_ip` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `setup_config` text COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`id`),
  KEY `idx_pid` (`pid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_setup`
--

LOCK TABLES `ax_setup` WRITE;
/*!40000 ALTER TABLE `ax_setup` DISABLE KEYS */;
INSERT INTO `ax_setup` (`id`, `pid`, `setup_id`, `setup_name`, `setup_about`, `setup_about_pic`, `setup_service_pic`, `setup_office_pic`, `setup_address`, `setup_phone`, `setup_add_time`, `setup_edit_time`, `setup_add_ip`, `setup_edit_ip`, `setup_config`) VALUES ('20260408134009592','A00','20260408134009592',NULL,'关于我们',NULL,NULL,NULL,NULL,NULL,1775626809592,1775626809592,NULL,NULL,NULL);
/*!40000 ALTER TABLE `ax_setup` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_shop`
--

DROP TABLE IF EXISTS `ax_shop`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_shop` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pid` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'A00',
  `merchant_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `shop_name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `shop_address` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `shop_phone` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `shop_cover` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `shop_latitude` decimal(10,6) DEFAULT NULL,
  `shop_longitude` decimal(10,6) DEFAULT NULL,
  `shop_open` int(11) NOT NULL DEFAULT '1' COMMENT '1=营业 0=暂停',
  `shop_desc` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `shop_tags` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'JSON array',
  `shop_rating` decimal(2,1) DEFAULT NULL,
  `shop_status` int(11) NOT NULL DEFAULT '1' COMMENT '1=正常 0=冻结',
  `shop_order` int(11) NOT NULL DEFAULT '9999',
  `shop_add_time` bigint(20) NOT NULL DEFAULT '0',
  `shop_edit_time` bigint(20) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_pid_status` (`pid`,`shop_status`),
  KEY `idx_location` (`shop_latitude`,`shop_longitude`),
  KEY `idx_merchant` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_shop`
--

LOCK TABLES `ax_shop` WRITE;
/*!40000 ALTER TABLE `ax_shop` DISABLE KEYS */;
INSERT INTO `ax_shop` (`id`, `pid`, `merchant_id`, `shop_name`, `shop_address`, `shop_phone`, `shop_cover`, `shop_latitude`, `shop_longitude`, `shop_open`, `shop_desc`, `shop_tags`, `shop_rating`, `shop_status`, `shop_order`, `shop_add_time`, `shop_edit_time`) VALUES ('202604091817476100002','A00','M20260409001','学海书院','湖南省怀化市鹤城区地磅巷','13549538589','/uploads/shop/c8613c240927422ba57d584e2679823e.png',27.572296,110.024092,1,'清新自然，有靓妹','十元一小时',NULL,1,0,1775729867610,1775731922961);
/*!40000 ALTER TABLE `ax_shop` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_study_booking`
--

DROP TABLE IF EXISTS `ax_study_booking`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_study_booking` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pid` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'A00',
  `book_user_id` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_room_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_room_title` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_seat_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_seat_label` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_day` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_time_start` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_time_end` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_time_mark` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_start_time` bigint(20) NOT NULL DEFAULT '0',
  `book_forms` json DEFAULT NULL,
  `book_status` int(11) NOT NULL DEFAULT '1',
  `book_code` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `book_add_time` bigint(20) NOT NULL DEFAULT '0',
  `book_edit_time` bigint(20) NOT NULL DEFAULT '0',
  `book_verify_time` bigint(20) DEFAULT NULL,
  `book_verify_by` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `book_pay_method` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `book_pay_amount` decimal(10,2) DEFAULT NULL,
  `book_pay_remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `book_cancel_reason` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `book_shop_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_study_user` (`book_user_id`,`pid`),
  KEY `idx_study_slot` (`book_room_id`,`book_time_mark`,`book_seat_id`),
  KEY `idx_study_day` (`book_day`,`book_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_study_booking`
--

LOCK TABLES `ax_study_booking` WRITE;
/*!40000 ALTER TABLE `ax_study_booking` DISABLE KEYS */;
INSERT INTO `ax_study_booking` (`id`, `pid`, `book_user_id`, `book_room_id`, `book_room_title`, `book_seat_id`, `book_seat_label`, `book_day`, `book_time_start`, `book_time_end`, `book_time_mark`, `book_start_time`, `book_forms`, `book_status`, `book_code`, `book_add_time`, `book_edit_time`, `book_verify_time`, `book_verify_by`, `book_pay_method`, `book_pay_amount`, `book_pay_remark`, `book_cancel_reason`, `book_shop_id`) VALUES ('202604091825493040001','A00','onS5o16MivLpiQ8JeiUPJjrnb6Jg','202604091819156810004','雅致自习室','202604091819244320006','A01','2026-04-09','19:35','22:00','R2026040919352200A8VC71',1775734500000,'[]',1,'452373885571',1775730349307,1775730349307,NULL,NULL,NULL,NULL,NULL,NULL,NULL),('202604091828368140001','A00','onS5o16MivLpiQ8JeiUPJjrnb6Jg','202604091819156810004','雅致自习室','202604091819244320006','A01','2026-04-10','08:00','20:00','R2026041008002000RVIH4C',1775779200000,'[]',1,'086387458264',1775730516818,1775730516818,NULL,NULL,NULL,NULL,NULL,NULL,NULL),('202604091933285890003','A00','onS5o1wlRst6bmK2RYqBq1XkUxoo','202604091819156810004','雅致自习室','202604091819297360026','B01','2026-04-11','15:15','18:30','R2026041115151830FZCTC5',1775891700000,'[]',1,'160650972558',1775734408594,1775734408594,NULL,NULL,NULL,NULL,NULL,NULL,NULL),('202604092040413300001','A00','onS5o1wlRst6bmK2RYqBq1XkUxoo','202604091819156810004','雅致自习室','202604091819244320006','A01','2026-04-10','20:25','21:45','R2026041020252145KNVTLV',1775823900000,'[]',1,'119107646348',1775738441336,1775738441336,NULL,NULL,NULL,NULL,NULL,NULL,NULL),('202604092041158820002','A00','onS5o1wlRst6bmK2RYqBq1XkUxoo','202604091819156810004','雅致自习室','202604091819297360026','B01','2026-04-11','08:00','14:55','R2026041108001455QVZBKI',1775865600000,'[]',1,'667964676099',1775738475883,1775738475883,NULL,NULL,NULL,NULL,NULL,NULL,NULL),('202604092041245910003','A00','onS5o1wlRst6bmK2RYqBq1XkUxoo','202604091819156810004','雅致自习室','202604091819297360026','B01','2026-04-11','18:35','22:00','R2026041118352200VFRUE3',1775903700000,'[]',1,'813078133394',1775738484591,1775738484591,NULL,NULL,NULL,NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `ax_study_booking` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_study_day`
--

DROP TABLE IF EXISTS `ax_study_day`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_study_day` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pid` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'A00',
  `study_day_room_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `study_day_str` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  `study_day_desc` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `study_times_json` json NOT NULL,
  `study_day_add_time` bigint(20) NOT NULL DEFAULT '0',
  `study_day_edit_time` bigint(20) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_room_day` (`study_day_room_id`,`study_day_str`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_study_day`
--

LOCK TABLES `ax_study_day` WRITE;
/*!40000 ALTER TABLE `ax_study_day` DISABLE KEYS */;
/*!40000 ALTER TABLE `ax_study_day` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_study_room`
--

DROP TABLE IF EXISTS `ax_study_room`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_study_room` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pid` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'A00',
  `shop_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `room_admin_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `room_title` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `room_desc` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `room_content` json DEFAULT NULL,
  `room_style` json DEFAULT NULL,
  `room_days` json DEFAULT NULL,
  `room_form_set` json DEFAULT NULL,
  `room_status` int(11) NOT NULL DEFAULT '1',
  `room_order` int(11) NOT NULL DEFAULT '9999',
  `room_add_time` bigint(20) NOT NULL DEFAULT '0',
  `room_edit_time` bigint(20) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_pid_status` (`pid`,`room_status`),
  KEY `idx_shop` (`shop_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_study_room`
--

LOCK TABLES `ax_study_room` WRITE;
/*!40000 ALTER TABLE `ax_study_room` DISABLE KEYS */;
INSERT INTO `ax_study_room` (`id`, `pid`, `shop_id`, `room_admin_id`, `room_title`, `room_desc`, `room_content`, `room_style`, `room_days`, `room_form_set`, `room_status`, `room_order`, `room_add_time`, `room_edit_time`) VALUES ('202604091819156810004','A00','202604091817476100002','M20260409001','雅致自习室','不允许乱丢垃圾，不允许大声喧哗','[]','{\"desc\": \"不允许乱丢垃圾，不允许大声喧哗\", \"coverUrl\": \"/uploads/shop/7f5227893ea14cce92095b5a3f391fcd.jpg\", \"priceNote\": \"10元/小时，到店支付\", \"timeSlots\": [{\"end\": \"22:00\", \"start\": \"08:00\"}]}',NULL,NULL,1,9999,1775729955687,1775731896974);
/*!40000 ALTER TABLE `ax_study_room` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_study_seat`
--

DROP TABLE IF EXISTS `ax_study_seat`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_study_seat` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pid` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'A00',
  `seat_room_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `seat_label` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `seat_sort` int(11) NOT NULL DEFAULT '0',
  `seat_enabled` int(11) NOT NULL DEFAULT '1',
  `seat_add_time` bigint(20) NOT NULL DEFAULT '0',
  `seat_edit_time` bigint(20) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_room_label` (`seat_room_id`,`seat_label`),
  KEY `idx_room` (`seat_room_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_study_seat`
--

LOCK TABLES `ax_study_seat` WRITE;
/*!40000 ALTER TABLE `ax_study_seat` DISABLE KEYS */;
INSERT INTO `ax_study_seat` (`id`, `pid`, `seat_room_id`, `seat_label`, `seat_sort`, `seat_enabled`, `seat_add_time`, `seat_edit_time`) VALUES ('202604091819244320006','A00','202604091819156810004','A01',0,1,1775729964433,1775729964433),('202604091819244390007','A00','202604091819156810004','A02',1,1,1775729964439,1775729964439),('202604091819244440008','A00','202604091819156810004','A03',2,1,1775729964444,1775729964444),('202604091819244490009','A00','202604091819156810004','A04',3,1,1775729964449,1775729964449),('202604091819244540010','A00','202604091819156810004','A05',4,1,1775729964454,1775729964454),('202604091819244570011','A00','202604091819156810004','A06',5,1,1775729964458,1775729964458),('202604091819244630012','A00','202604091819156810004','A07',6,1,1775729964463,1775729964463),('202604091819244660013','A00','202604091819156810004','A08',7,1,1775729964466,1775729964466),('202604091819244690014','A00','202604091819156810004','A09',8,1,1775729964470,1775729964470),('202604091819244730015','A00','202604091819156810004','A10',9,1,1775729964473,1775729964473),('202604091819244760016','A00','202604091819156810004','A11',10,1,1775729964476,1775729964476),('202604091819244800017','A00','202604091819156810004','A12',11,1,1775729964481,1775729964481),('202604091819244830018','A00','202604091819156810004','A13',12,1,1775729964483,1775729964483),('202604091819244860019','A00','202604091819156810004','A14',13,1,1775729964486,1775729964486),('202604091819244890020','A00','202604091819156810004','A15',14,1,1775729964489,1775729964489),('202604091819244920021','A00','202604091819156810004','A16',15,1,1775729964492,1775729964492),('202604091819244960022','A00','202604091819156810004','A17',16,1,1775729964496,1775729964496),('202604091819244990023','A00','202604091819156810004','A18',17,1,1775729964499,1775729964499),('202604091819245020024','A00','202604091819156810004','A19',18,1,1775729964502,1775729964502),('202604091819245060025','A00','202604091819156810004','A20',19,1,1775729964506,1775729964506),('202604091819297360026','A00','202604091819156810004','B01',0,1,1775729969736,1775729969736),('202604091819297400027','A00','202604091819156810004','B02',1,1,1775729969740,1775729969740),('202604091819297440028','A00','202604091819156810004','B03',2,1,1775729969744,1775729969744),('202604091819297480029','A00','202604091819156810004','B04',3,1,1775729969748,1775729969748),('202604091819297510030','A00','202604091819156810004','B05',4,1,1775729969751,1775729969751),('202604091819297530031','A00','202604091819156810004','B06',5,1,1775729969754,1775729969754),('202604091819297570032','A00','202604091819156810004','B07',6,1,1775729969757,1775729969757),('202604091819297600033','A00','202604091819156810004','B08',7,1,1775729969760,1775729969760),('202604091819297640034','A00','202604091819156810004','B09',8,1,1775729969764,1775729969764),('202604091819297670035','A00','202604091819156810004','B10',9,1,1775729969767,1775729969767),('202604091819297690036','A00','202604091819156810004','B11',10,1,1775729969770,1775729969770),('202604091819297730037','A00','202604091819156810004','B12',11,1,1775729969773,1775729969773),('202604091819297770038','A00','202604091819156810004','B13',12,1,1775729969777,1775729969777),('202604091819297800039','A00','202604091819156810004','B14',13,1,1775729969780,1775729969780),('202604091819297830040','A00','202604091819156810004','B15',14,1,1775729969783,1775729969783),('202604091819297860041','A00','202604091819156810004','B16',15,1,1775729969786,1775729969786),('202604091819297890042','A00','202604091819156810004','B17',16,1,1775729969789,1775729969789),('202604091819297920043','A00','202604091819156810004','B18',17,1,1775729969792,1775729969792),('202604091819297940044','A00','202604091819156810004','B19',18,1,1775729969794,1775729969794),('202604091819297970045','A00','202604091819156810004','B20',19,1,1775729969797,1775729969797);
/*!40000 ALTER TABLE `ax_study_seat` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ax_user`
--

DROP TABLE IF EXISTS `ax_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `ax_user` (
  `id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `pid` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'A00',
  `user_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_mini_openid` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_status` int(11) NOT NULL DEFAULT '1',
  `user_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `user_mobile` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `user_login_cnt` int(11) NOT NULL DEFAULT '0',
  `user_login_time` bigint(20) DEFAULT NULL,
  `user_add_time` bigint(20) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_openid_pid` (`user_mini_openid`,`pid`),
  KEY `idx_pid` (`pid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ax_user`
--

LOCK TABLES `ax_user` WRITE;
/*!40000 ALTER TABLE `ax_user` DISABLE KEYS */;
INSERT INTO `ax_user` (`id`, `pid`, `user_id`, `user_mini_openid`, `user_status`, `user_name`, `user_mobile`, `user_login_cnt`, `user_login_time`, `user_add_time`) VALUES ('202604091815163800001','A00','202604091815163800001','onS5o16MivLpiQ8JeiUPJjrnb6Jg',1,'颜如玉','13549538589',4,1775738413028,1775729716380),('202604091907588080002','A00','202604091907588080002','onS5o1wlRst6bmK2RYqBq1XkUxoo',1,'哈哈','13549538589',1,1775732878808,1775732878808);
/*!40000 ALTER TABLE `ax_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping events for database 'liborder'
--

--
-- Dumping routines for database 'liborder'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-04-09 13:41:06
