package cc.aspark.contentservice.service.impl;

import cc.aspark.contentservice.mapper.CommentLikeMapper;
import cc.aspark.contentservice.model.entity.CommentLike;
import cc.aspark.contentservice.service.CommentLikeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class CommentLikeServiceImpl extends ServiceImpl<CommentLikeMapper, CommentLike>
        implements CommentLikeService {
}
