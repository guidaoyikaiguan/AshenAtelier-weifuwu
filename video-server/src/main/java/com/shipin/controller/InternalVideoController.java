package com.shipin.controller;

import com.shipin.common.entity.po.Video;
import com.shipin.common.entity.query.VideoQuery;
import com.shipin.service.VideoService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/internal/video")
public class InternalVideoController {

    @Resource
    private VideoService videoService;

    @GetMapping("/{videoId}")
    public Video getVideoById(@PathVariable Integer videoId) {
        return videoService.getVideoByVideoId(videoId);
    }

    @GetMapping("/list")
    public List<Video> getUserVideos(@RequestParam("userId") Integer userId,
                                     @RequestParam("pageNo") Integer pageNo,
                                     @RequestParam("pageSize") Integer pageSize) {
        VideoQuery query = new VideoQuery();
        query.setUserId(userId);
        if (pageNo != null && pageSize != null) {
            query.setPageNo(pageNo);
            query.setPageSize(pageSize);
        }
        return videoService.findListByParam(query);
    }

    @GetMapping("/count")
    public Integer getUserVideoCount(@RequestParam("userId") Integer userId) {
        VideoQuery query = new VideoQuery();
        query.setUserId(userId);
        return videoService.findCountByParam(query);
    }

    @GetMapping("/user-total-likes")
    public Integer getUserTotalLikes(@RequestParam("userId") Integer userId) {
        return videoService.selectUserLikes(userId);
    }

    @GetMapping("/user-total-plays")
    public Integer getUserTotalPlays(@RequestParam("userId") Integer userId) {
        return videoService.selectUserPlays(userId);
    }

    @PostMapping("/list-page")
    public List<Video> findListByPage(@RequestBody VideoQuery query) {
        return videoService.selectVideo(query);
    }

    @DeleteMapping("/{videoId}")
    public Map<String, Object> deleteVideo(@PathVariable Integer videoId,
                                           @RequestHeader("X-User-Id") Integer userId) {
        VideoQuery query = new VideoQuery();
        query.setVideoId(videoId);
        List<Video> videos = videoService.findListByParam(query);
        if (videos == null || videos.isEmpty()) {
            return java.util.Collections.singletonMap("error", "视频不存在");
        }
        Video video = videos.get(0);
        if (!video.getUserId().equals(userId)) {
            return java.util.Collections.singletonMap("error", "无权限");
        }
        videoService.deleteVideoByVideoId(videoId);
        return java.util.Collections.singletonMap("success", true);
    }

    @PutMapping("/{videoId}")
    public Map<String, Object> updateVideo(@PathVariable Integer videoId,
                                           @RequestBody Video video,
                                           @RequestHeader("X-User-Id") Integer userId) {
        VideoQuery query = new VideoQuery();
        query.setVideoId(videoId);
        List<Video> videos = videoService.findListByParam(query);
        if (videos == null || videos.isEmpty()) {
            return java.util.Collections.singletonMap("error", "视频不存在");
        }
        Video existing = videos.get(0);
        if (!existing.getUserId().equals(userId)) {
            return java.util.Collections.singletonMap("error", "无权限");
        }
        video.setUpdateTime(new java.util.Date());
        videoService.updateVideoByVideoId(video, videoId);
        return java.util.Collections.singletonMap("success", true);
    }
}
