package com.example.agentlab.controller;


import com.example.agentlab.chat.CopywritingService;
import com.example.agentlab.chat.Post;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatClientController {

    @Autowired
    private CopywritingService copywritingService;


    @GetMapping(value = "/generate", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Post generate(@RequestParam String product, @RequestParam String audience) {
        return copywritingService.generateStrict(product, audience);
    }


}
