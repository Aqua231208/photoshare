package cn.lingnan.photo.controller;

import cn.lingnan.photo.annotation.LoginUser;
import cn.lingnan.photo.service.TpChatMsgService;
import cn.lingnan.photo.util.Result;
import cn.lingnan.photo.vo.ChatMessageVO;
import cn.lingnan.photo.vo.ChatSessionVO;
import cn.lingnan.photo.vo.SendMessageRequest;
import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import cn.lingnan.photo.vo.PageResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "聊天相关接口")
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    @Autowired
    private TpChatMsgService chatMsgService;

    @Operation(summary = "发送消息")
    @PostMapping("/send")
    public Result<?> sendMessage(@RequestBody SendMessageRequest request,
                                  @LoginUser Integer userId) {
        chatMsgService.sendMessage(userId, request);
        return Result.ok();
    }

    @Operation(summary = "发送图片卡片消息")
    @PostMapping("/send/image")
    public Result<?> sendImageCard(
            @Parameter(description = "接收者用户ID", required = true) @RequestParam Integer recvUserId,
            @Parameter(description = "图片ID", required = true) @RequestParam Integer imageId,
            @LoginUser Integer userId) {
        chatMsgService.sendImageCard(userId, recvUserId, imageId);
        return Result.ok();
    }

    @Operation(summary = "获取聊天消息列表")
    @GetMapping("/list")
    public Result<PageResult<ChatMessageVO>> getChatList(
            @Parameter(description = "对方用户ID", required = true) @RequestParam Integer targetUserId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Integer pageSize,
            @LoginUser Integer userId) {
        IPage<ChatMessageVO> messagePage = chatMsgService.getChatMessageList(userId, targetUserId, pageNum, pageSize);
        return Result.ok(PageResult.of(messagePage));
    }

    @Operation(summary = "获取聊天会话列表")
    @GetMapping("/session/list")
    public Result<List<ChatSessionVO>> getChatSessionList(@LoginUser Integer userId) {
        List<ChatSessionVO> sessionList = chatMsgService.getChatSessionList(userId);
        return Result.ok(sessionList);
    }

    @Operation(summary = "标记消息为已读")
    @PostMapping("/read")
    public Result<Map<String, Object>> markAsRead(
            @Parameter(description = "消息ID") @RequestParam(required = false) Long msgId,
            @Parameter(description = "对方用户ID") @RequestParam(required = false) Integer targetUserId,
            @LoginUser Integer userId) {
        int count = chatMsgService.markAsRead(userId, msgId, targetUserId);

        Map<String, Object> result = new HashMap<>();
        result.put("markedCount", count);
        return Result.ok(result);
    }
}
