package com.shipin.user.controller;

import com.shipin.common.annotation.LoginRequired;
import com.shipin.common.entity.enums.ResponseCodeEnum;
import com.shipin.common.entity.po.Fans;
import com.shipin.common.entity.po.User;
import com.shipin.common.entity.po.Video;
import com.shipin.common.entity.query.VideoQuery;
import com.shipin.common.entity.vo.Result;
import com.shipin.common.feign.VideoFeignClient;
import com.shipin.common.utils.JwtUtil;
import com.shipin.user.service.impl.UserServiceImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Value("${app.storage.root:D:/shipin}")
    private String storageRoot;

    @Resource
    private UserServiceImpl userService;
    @Resource
    private JwtUtil jwtUtil;
    @Resource
    private VideoFeignClient videoFeignClient;

    @LoginRequired
    @RequestMapping("/getUserInfo")
    public Result getUserInfo(Integer userId) {
        if (userId == null) return Result.error(400, "用户ID不能为空");
        User user = userService.getUserByUserId(userId);
        if (user == null) return Result.error(404, "用户不存在");
        return Result.success(buildUserInfoMap(user));
    }

    @LoginRequired
    @RequestMapping("/getAttentionUserInfo")
    public Result getAttentionUserInfo(Integer userId, HttpServletRequest request) {
        if (userId == null) return Result.error(400, "用户ID不能为空");
        User user = userService.getUserByUserId(userId);
        if (user == null) return Result.error(404, "用户不存在");
        String token = extractToken(request);
        if (token != null) {
            Integer userIdFromToken = jwtUtil.getUserIdFromToken(token);
            if (userIdFromToken != null) {
                userService.insertClicks(userId, userIdFromToken);
            }
        }
        return Result.success(buildUserInfoMap(user));
    }

    @LoginRequired
    @RequestMapping("/getEXAttentionUserInfo")
    public Result getEXAttentionUserInfo(Integer userId) {
        if (userId == null) return Result.error(400, "用户ID不能为空");
        User user = userService.getUserByUserId(userId);
        if (user == null) return Result.error(404, "用户不存在");
        return Result.success(buildUserInfoMap(user));
    }

    @LoginRequired
    @RequestMapping("/updateUserInfo")
    public Result updateUserInfo(@RequestBody User user, HttpSession session) {
        Integer sessionUserId = (Integer) session.getAttribute("userId");
        if (sessionUserId == null) return Result.error(ResponseCodeEnum.NOT_LOGIN.getCode(), "用户未登录");
        user.setUserId(sessionUserId);
        try {
            userService.updateUserByUserId(user, sessionUserId);
            return getUserInfo(sessionUserId);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @LoginRequired
    @RequestMapping("/uploadAvatar")
    public Result uploadAvatar(@RequestParam("avatar") MultipartFile avatar, HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) return Result.error(ResponseCodeEnum.NOT_LOGIN.getCode(), "用户未登录");
        String avatarUrl = userService.uploadAvatar(userId, avatar);
        return Result.success(Collections.singletonMap("avatarUrl", avatarUrl));
    }

    @LoginRequired
    @RequestMapping(value = "/getFollowingList", method = RequestMethod.POST)
    public Result getFollowingList(@RequestBody Fans fans, @RequestParam Integer type) {
        Integer userId = fans.getUserId();
        if (userId == null) return Result.error(400, "用户ID不能为空");
        if (type == 1) fans.setIsCreateTime(true);
        if (type == 2) fans.setIsClicks(true);
        List<User> followingList = userService.getFollowingList(fans);
        return Result.success(buildUserListMap(followingList));
    }

    @LoginRequired
    @RequestMapping(value = "/getFollowerList", method = RequestMethod.POST)
    public Result getFollowerList(@RequestBody Fans fans, HttpServletRequest request) {
        Integer userId = fans.getUserId();
        if (userId == null) return Result.error(400, "用户ID不能为空");
        String token = extractToken(request);
        Integer userIdFromToken = token != null ? jwtUtil.getUserIdFromToken(token) : null;
        List<User> followerList = userService.getFollowerList(fans);
        List<Map<String, Object>> resultList = new ArrayList<>();
        for (User u : followerList) {
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("id", u.getUserId());
            userMap.put("nickName", u.getNickName());
            userMap.put("description", u.getMySignature() != null ? u.getMySignature() : "");
            userMap.put("avatar", u.getAvatar() != null ? "/avatar/" + u.getAvatar() : "/default-avatar.png");
            userMap.put("isFollow", userIdFromToken != null ? userService.selectFollow(u.getUserId(), userIdFromToken) : false);
            resultList.add(userMap);
        }
        return Result.success(resultList);
    }

    @LoginRequired
    @RequestMapping("/followUser")
    public Result followUser(Integer userId, HttpServletRequest request) {
        String token = extractToken(request);
        if (token == null) return Result.error(ResponseCodeEnum.NOT_LOGIN.getCode(), "用户未登录");
        Integer userIdFromToken = jwtUtil.getUserIdFromToken(token);
        if (userIdFromToken == null) return Result.error(ResponseCodeEnum.NOT_LOGIN.getCode(), "用户未登录");
        if (userIdFromToken.equals(userId)) return Result.error(400, "不能关注自己");
        Boolean ifFollow = userService.selectFollow(userId, userIdFromToken);
        if (ifFollow) {
            userService.delFollowUser(userIdFromToken, userId);
            return Result.success("取消关注成功");
        }
        try {
            userService.followUser(userIdFromToken, userId);
            return Result.success("关注成功");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @LoginRequired
    @RequestMapping("/selectIfFollow")
    public Result selectIfFollow(Integer userId, HttpServletRequest request) {
        String token = extractToken(request);
        if (token == null) return Result.error(ResponseCodeEnum.NOT_LOGIN.getCode(), "用户未登录");
        Integer userIdFromToken = jwtUtil.getUserIdFromToken(token);
        return Result.success(userService.selectFollow(userId, userIdFromToken));
    }

    @LoginRequired
    @RequestMapping("/getUserVideos")
    public Result getUserVideos(Integer userId, Integer pageNo) {
        if (userId == null) return Result.error(400, "用户ID不能为空");
        try {
            if (pageNo == null || pageNo <= 0) pageNo = 1;
            List<Video> videoList = videoFeignClient.getUserVideos(userId, pageNo, 18);
            return Result.success(videoList);
        } catch (Exception e) {
            return Result.error("获取视频列表失败: " + e.getMessage());
        }
    }

    @LoginRequired
    @RequestMapping("/getUserVideoCount")
    public Result getUserVideoCount(Integer userId) {
        if (userId == null) return Result.error(400, "用户ID不能为空");
        try {
            Integer count = videoFeignClient.getUserVideoCount(userId);
            return Result.success(count);
        } catch (Exception e) {
            return Result.error("获取视频数量失败: " + e.getMessage());
        }
    }

    @LoginRequired
    @RequestMapping("/getUserTotalLikes")
    public Result getUserTotalLikes(Integer userId, HttpServletRequest request) {
        if (userId == null) return Result.error(ResponseCodeEnum.NOT_LOGIN.getCode(), "用户未登录");
        try {
            Integer totalLikes = videoFeignClient.getUserTotalLikes(userId);
            return Result.success(totalLikes);
        } catch (Exception e) {
            return Result.error("获取总获赞数失败: " + e.getMessage());
        }
    }

    @LoginRequired
    @RequestMapping("/getUserTotalPlays")
    public Result getUserTotalPlays(Integer userId, HttpServletRequest request) {
        if (userId == null) return Result.error(ResponseCodeEnum.NOT_LOGIN.getCode(), "用户未登录");
        try {
            Integer totalPlays = videoFeignClient.getUserTotalPlays(userId);
            return Result.success(totalPlays);
        } catch (Exception e) {
            return Result.error("获取总播放量失败: " + e.getMessage());
        }
    }

    // === 内部接口（Feign 调用）===

    @GetMapping("/internal/info/{userId}")
    public Map<String, Object> getUserInfoInternal(@PathVariable Integer userId) {
        User user = userService.getUserByUserId(userId);
        if (user == null) return null;
        Map<String, Object> map = new HashMap<>();
        map.put("userId", user.getUserId());
        map.put("nickName", user.getNickName());
        String avatar = user.getAvatar();
        map.put("avatar", avatar != null ? "/avatar/" + avatar : "/default-avatar.png");
        map.put("signature", user.getMySignature() != null ? user.getMySignature() : "");
        return map;
    }

    @GetMapping("/internal/follower-count/{userId}")
    public Map<String, Object> getFollowerCountInternal(@PathVariable Integer userId) {
        Map<String, Object> map = new HashMap<>();
        map.put("followerCount", userService.getFollowerCount(userId));
        map.put("followingCount", userService.getFollowingCount(userId));
        return map;
    }

    @GetMapping("/internal/following/{userId}")
    public List<Map<String, Object>> getFollowingListInternal(@PathVariable Integer userId) {
        Fans fans = new Fans();
        fans.setUserId(userId);
        fans.setIsCreateTime(true);
        List<User> followingList = userService.getFollowingList(fans);
        List<Map<String, Object>> resultList = new ArrayList<>();
        for (User u : followingList) {
            Map<String, Object> userMap = new HashMap<>();
            userMap.put("id", u.getUserId());
            userMap.put("userId", u.getUserId());
            userMap.put("nickName", u.getNickName());
            String avatar = u.getAvatar();
            userMap.put("avatar", avatar != null ? "/avatar/" + avatar : "/default-avatar.png");
            resultList.add(userMap);
        }
        return resultList;
    }

    @GetMapping("/internal/user/{userId}")
    public User getUserByUserIdInternal(@PathVariable Integer userId) {
        return userService.getUserByUserId(userId);
    }

    @PostMapping("/internal/list-page")
    public List<User> findListByPageInternal(@RequestBody com.shipin.common.entity.query.UserQuery query) {
        return userService.findListByPage(query).getList();
    }

    @PostMapping("/internal/ban/{userId}")
    public Map<String, Object> banUserInternal(@PathVariable Integer userId) {
        userService.banUser(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        return result;
    }

    @PostMapping("/internal/unban/{userId}")
    public Map<String, Object> unbanUserInternal(@PathVariable Integer userId) {
        userService.unbanUser(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        return result;
    }

    // === 辅助方法 ===

    private Map<String, Object> buildUserInfoMap(User user) {
        Map<String, Object> map = new HashMap<>();
        map.put("userId", user.getUserId());
        map.put("email", user.getEmail());
        map.put("nickName", user.getNickName());
        map.put("userName", "bili");
        String avatar = user.getAvatar();
        map.put("avatar", avatar != null ? "/avatar/" + avatar : "/default-avatar.png");
        map.put("createTime", user.getCreateTime());
        map.put("updateTime", user.getUpdateTime());
        map.put("signature", user.getMySignature() != null ? user.getMySignature() : "");
        String genderStr = "secret";
        if (user.getGender() != null) {
            if (user.getGender() == 1) genderStr = "male";
            else if (user.getGender() == 2) genderStr = "female";
        }
        map.put("gender", genderStr);
        map.put("myCoin", user.getMyCoin() != null ? user.getMyCoin() : 0);
        map.put("level", 1);
        map.put("isVip", false);
        map.put("followingCount", userService.getFollowingCount(user.getUserId()));
        map.put("followerCount", userService.getFollowerCount(user.getUserId()));
        map.put("likeCount", 0);
        map.put("playCount", 0);
        map.put("regTime", user.getCreateTime());
        map.put("coverImage", "");
        map.put("my_Announcement", user.getMy_Announcement() != null ? user.getMy_Announcement() : "");
        return map;
    }

    private List<Map<String, Object>> buildUserListMap(List<User> users) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getUserId());
            m.put("nickName", u.getNickName());
            m.put("description", u.getMySignature() != null ? u.getMySignature() : "");
            m.put("avatar", u.getAvatar() != null ? "/avatar/" + u.getAvatar() : "/default-avatar.png");
            result.add(m);
        }
        return result;
    }

    private String extractToken(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            return token.substring(7);
        }
        return null;
    }
}
