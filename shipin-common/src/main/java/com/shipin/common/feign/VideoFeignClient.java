package com.shipin.common.feign;

import com.shipin.common.entity.po.Video;
import com.shipin.common.entity.query.VideoQuery;
import com.shipin.common.entity.vo.PaginationResultVO;
import com.shipin.common.entity.vo.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@FeignClient(name = "shipin")
public interface VideoFeignClient {

    @GetMapping("/internal/video/{videoId}")
    Video getVideoById(@PathVariable("videoId") Integer videoId);

    @GetMapping("/internal/video/list")
    List<Video> getUserVideos(@RequestParam("userId") Integer userId,
                              @RequestParam("pageNo") Integer pageNo,
                              @RequestParam("pageSize") Integer pageSize);

    @GetMapping("/internal/video/count")
    Integer getUserVideoCount(@RequestParam("userId") Integer userId);

    @GetMapping("/internal/video/user-total-likes")
    Integer getUserTotalLikes(@RequestParam("userId") Integer userId);

    @GetMapping("/internal/video/user-total-plays")
    Integer getUserTotalPlays(@RequestParam("userId") Integer userId);

    @PostMapping("/internal/video/list-page")
    List<Video> findListByPage(@RequestBody VideoQuery query);

    @DeleteMapping("/internal/video/{videoId}")
    Map<String, Object> deleteVideo(@PathVariable("videoId") Integer videoId,
                                    @RequestHeader("X-User-Id") Integer userId);

    @PutMapping("/internal/video/{videoId}")
    Map<String, Object> updateVideo(@PathVariable("videoId") Integer videoId,
                                    @RequestBody Video video,
                                    @RequestHeader("X-User-Id") Integer userId);
}
