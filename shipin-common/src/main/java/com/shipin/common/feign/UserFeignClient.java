package com.shipin.common.feign;

import com.shipin.common.entity.po.User;
import com.shipin.common.entity.query.UserQuery;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
//声明这是一个远程调用客户端，调用 user-service 服务
@FeignClient(name = "user-service")
public interface UserFeignClient {

    @GetMapping("/api/user/internal/info/{userId}")
    Map<String, Object> getUserInfo(@PathVariable("userId") Integer userId);

    @GetMapping("/api/user/internal/user/{userId}")
    User getUserByUserId(@PathVariable("userId") Integer userId);

    @GetMapping("/api/user/internal/follower-count/{userId}")
    Map<String, Object> getFollowerCount(@PathVariable("userId") Integer userId);

    @GetMapping("/api/user/internal/following/{userId}")
    List<Map<String, Object>> getFollowingList(@PathVariable("userId") Integer userId);

    @PostMapping("/api/user/internal/list-page")
    List<User> findListByPage(@RequestBody UserQuery query);

    @PostMapping("/api/user/internal/ban/{userId}")
    Map<String, Object> banUser(@PathVariable("userId") Integer userId);

    @PostMapping("/api/user/internal/unban/{userId}")
    Map<String, Object> unbanUser(@PathVariable("userId") Integer userId);
}
