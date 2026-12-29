-- 仅用于课程演示，请在空表执行一次
SET NAMES utf8mb4;
USE lab_booking;
SET time_zone='+08:00';
START TRANSACTION;
SET @hash='$2b$12$54QZ6eIEmUM5LpsIGmJcYOPt4CV0eYUP55w/cFJIrNSHPeXs3ErAu';
INSERT INTO app_user(user_id,user_no,full_name,password_hash,user_role,gender) VALUES
(1,'TeacherZhang','张老师',@hash,'管理员','男'),
(2,'202440405110','覃安琪',@hash,'学生','女'),
(3,'202440405137','余紫薇',@hash,'学生','女'),
(4,'202440405142','彭思思',@hash,'学生','女'),
(5,'202440405155','张明',@hash,'学生','男'),
(6,'202440405169','李瑞',@hash,'学生','男'),
(7,'202440405189','王丹',@hash,'学生','女'),
(8,'202440405116','陈雨欣',@hash,'学生','女'),
(9,'202440405123','刘浩然',@hash,'学生','男'),
(10,'202440405146','周佳怡',@hash,'学生','女'),
(11,'202440405178','徐子轩',@hash,'学生','男');
INSERT INTO lab_room VALUES
(1,'NET','华为网络工程实验室','网络工程楼 201',1),
(2,'AI','类脑科学与神经计算重点实验室','科研楼 302',1),
(3,'CS','湖北省计算机实验教学示范中心','计算机楼 401',1),
(4,'DEV','湖北省服务外包实习（训）中心','实训楼 202',1);
INSERT INTO device_category VALUES
(1,'网络通信','网络搭建与测试'),(2,'智能计算','图形与人工智能计算'),
(3,'教学终端','课程实践'),(4,'图像采集','机器视觉'),(5,'开发平台','项目开发');
INSERT INTO device VALUES
(1,'NET-001','网络路由器','AR2220','可预约',1,1),
(2,'AI-001','图形计算工作站','RTX A5000','可预约',2,2),
(3,'CS-001','程序设计终端','ThinkCentre M90t','可预约',3,3),
(4,'NET-002','网络交换机','S5735','可预约',1,1),
(5,'AI-002','深度学习服务器','A100','可预约',2,2),
(6,'DEV-001','软件测试终端','OptiPlex 7010','可预约',4,3),
(7,'NET-003','无线接入点','AirEngine 5761','可预约',1,1),
(8,'AI-003','机器视觉相机','MV-CA050','可预约',2,4),
(9,'CS-002','嵌入式开发板','STM32F407','可预约',3,5),
(10,'DEV-002','项目开发工作站','ThinkStation P3','可预约',4,5),
(11,'NET-004','网络测试仪','LinkIQ','可预约',1,1),
(12,'AI-004','图像处理终端','RTX 4060','可预约',2,3);

INSERT INTO device_slot(device_id,start_at,end_at)
WITH RECURSIVE days(d) AS (SELECT CURDATE() UNION ALL SELECT d+INTERVAL 1 DAY FROM days WHERE d<CURDATE()+INTERVAL 30 DAY),
hours(h) AS (SELECT 8 UNION ALL SELECT h+1 FROM hours WHERE h<19)
SELECT device_id,d+INTERVAL h HOUR,d+INTERVAL (h+1) HOUR
FROM device CROSS JOIN days CROSS JOIN hours WHERE h NOT IN (12,13);
COMMIT;
