.class public final Lcom/live/view/player/LivePlayerController;
.super Landroid/widget/FrameLayout;
.source "SourceFile"


# instance fields
.field private a:Lz9/a;

.field public b:Ljava/util/Map;


# direct methods
.method public constructor <init>(Landroid/content/Context;Landroid/util/AttributeSet;)V
    .locals 1

    .line 1
    const-string v0, "context"

    .line 2
    .line 3
    invoke-static {p1, v0}, Lne/k;->f(Ljava/lang/Object;Ljava/lang/String;)V

    .line 4
    .line 5
    .line 6
    new-instance v0, Ljava/util/LinkedHashMap;

    .line 7
    .line 8
    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 9
    .line 10
    .line 11
    iput-object v0, p0, Lcom/live/view/player/LivePlayerController;->b:Ljava/util/Map;

    .line 12
    .line 13
    invoke-direct {p0, p1, p2}, Landroid/widget/FrameLayout;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;)V

    .line 14
    .line 15
    .line 16
    move-object p2, p1

    .line 17
    check-cast p2, Lz9/a;

    .line 18
    .line 19
    iput-object p2, p0, Lcom/live/view/player/LivePlayerController;->a:Lz9/a;

    .line 20
    .line 21
    invoke-static {p1}, Landroid/view/LayoutInflater;->from(Landroid/content/Context;)Landroid/view/LayoutInflater;

    .line 22
    .line 23
    .line 24
    move-result-object p1

    .line 25
    sget p2, Lcom/live/R$layout;->layout_live_player_controller:I

    .line 26
    .line 27
    const/4 v0, 0x1

    .line 28
    invoke-virtual {p1, p2, p0, v0}, Landroid/view/LayoutInflater;->inflate(ILandroid/view/ViewGroup;Z)Landroid/view/View;

    .line 29
    .line 30
    .line 31
    return-void
.end method

.method public static synthetic a(Lcom/live/view/player/LivePlayerController;)V
    .locals 0

    .line 1
    invoke-static {p0}, Lcom/live/view/player/LivePlayerController;->setSwitchingHide$lambda$0(Lcom/live/view/player/LivePlayerController;)V

    return-void
.end method

.method private static final setSwitchingHide$lambda$0(Lcom/live/view/player/LivePlayerController;)V
    .locals 1

    .line 1
    const-string v0, "this$0"

    .line 2
    .line 3
    invoke-static {p0, v0}, Lne/k;->f(Ljava/lang/Object;Ljava/lang/String;)V

    .line 4
    .line 5
    .line 6
    sget v0, Lcom/live/R$id;->mTvPlayStatus:I

    .line 7
    .line 8
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 9
    .line 10
    .line 11
    move-result-object p0

    .line 12
    check-cast p0, Landroid/widget/TextView;

    .line 13
    .line 14
    const/16 v0, 0x8

    .line 15
    .line 16
    invoke-virtual {p0, v0}, Landroid/view/View;->setVisibility(I)V

    .line 17
    .line 18
    .line 19
    return-void
.end method


# virtual methods
.method public b(I)Landroid/view/View;
    .locals 2

    .line 1
    iget-object v0, p0, Lcom/live/view/player/LivePlayerController;->b:Ljava/util/Map;

    invoke-static {p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v1

    invoke-interface {v0, v1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/view/View;

    if-nez v1, :cond_1

    invoke-virtual {p0, p1}, Landroid/view/View;->findViewById(I)Landroid/view/View;

    move-result-object v1

    if-eqz v1, :cond_0

    invoke-static {p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p1

    invoke-interface {v0, p1, v1}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_0

    :cond_0
    const/4 v1, 0x0

    :cond_1
    :goto_0
    return-object v1
.end method

.method public final c()V
    .locals 2

    .line 1
    sget v0, Lcom/live/R$id;->mTextChannelNo:I

    .line 2
    .line 3
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 4
    .line 5
    .line 6
    move-result-object v0

    .line 7
    check-cast v0, Landroid/widget/TextView;

    .line 8
    .line 9
    const/16 v1, 0x8

    .line 10
    .line 11
    invoke-virtual {v0, v1}, Landroid/view/View;->setVisibility(I)V

    .line 12
    .line 13
    .line 14
    return-void
.end method

.method public final d()V
    .locals 4

    .line 1
    sget v0, Lcom/live/R$id;->mTvPlayStatus:I

    .line 2
    .line 3
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 4
    .line 5
    .line 6
    move-result-object v1

    .line 7
    check-cast v1, Landroid/widget/TextView;

    .line 8
    .line 9
    invoke-virtual {v1}, Landroid/view/View;->getVisibility()I

    .line 10
    .line 11
    .line 12
    move-result v1

    .line 13
    if-nez v1, :cond_0

    .line 14
    .line 15
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 16
    .line 17
    .line 18
    move-result-object v1

    .line 19
    check-cast v1, Landroid/widget/TextView;

    .line 20
    .line 21
    invoke-virtual {p0}, Landroid/view/View;->getContext()Landroid/content/Context;

    .line 22
    .line 23
    .line 24
    move-result-object v2

    .line 25
    sget v3, Lcom/module/R$string;->vod_menu_switch_player_success:I

    .line 26
    .line 27
    invoke-virtual {v2, v3}, Landroid/content/Context;->getString(I)Ljava/lang/String;

    .line 28
    .line 29
    .line 30
    move-result-object v2

    .line 31
    invoke-virtual {v1, v2}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 32
    .line 33
    .line 34
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 35
    .line 36
    .line 37
    move-result-object v0

    .line 38
    check-cast v0, Landroid/widget/TextView;

    .line 39
    .line 40
    new-instance v1, Lo8/n;

    .line 41
    .line 42
    invoke-direct {v1, p0}, Lo8/n;-><init>(Lcom/live/view/player/LivePlayerController;)V

    .line 43
    .line 44
    .line 45
    const-wide/16 v2, 0xbb8

    .line 46
    .line 47
    invoke-virtual {v0, v1, v2, v3}, Landroid/view/View;->postDelayed(Ljava/lang/Runnable;J)Z

    .line 48
    .line 49
    .line 50
    sget v0, Lcom/live/R$id;->mBufferView:I

    .line 51
    .line 52
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 53
    .line 54
    .line 55
    move-result-object v0

    .line 56
    check-cast v0, Lcom/live/view/player/LivePlayerBufferView;

    .line 57
    .line 58
    invoke-virtual {v0}, Lcom/live/view/player/LivePlayerBufferView;->e()V

    .line 59
    .line 60
    .line 61
    :cond_0
    return-void
.end method

.method public final e()V
    .locals 4

    .line 1
    sget v0, Lcom/live/R$id;->mTvPlayStatus:I

    .line 2
    .line 3
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 4
    .line 5
    .line 6
    move-result-object v1

    .line 7
    check-cast v1, Landroid/widget/TextView;

    .line 8
    .line 9
    invoke-virtual {p0}, Landroid/view/View;->getContext()Landroid/content/Context;

    .line 10
    .line 11
    .line 12
    move-result-object v2

    .line 13
    sget v3, Lcom/module/R$string;->vod_menu_switching_player:I

    .line 14
    .line 15
    invoke-virtual {v2, v3}, Landroid/content/Context;->getString(I)Ljava/lang/String;

    .line 16
    .line 17
    .line 18
    move-result-object v2

    .line 19
    invoke-virtual {v1, v2}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 20
    .line 21
    .line 22
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 23
    .line 24
    .line 25
    move-result-object v0

    .line 26
    check-cast v0, Landroid/widget/TextView;

    .line 27
    .line 28
    const/4 v1, 0x0

    .line 29
    invoke-virtual {v0, v1}, Landroid/view/View;->setVisibility(I)V

    .line 30
    .line 31
    .line 32
    sget v0, Lcom/live/R$id;->mBufferView:I

    .line 33
    .line 34
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 35
    .line 36
    .line 37
    move-result-object v0

    .line 38
    check-cast v0, Lcom/live/view/player/LivePlayerBufferView;

    .line 39
    .line 40
    invoke-virtual {v0}, Lcom/live/view/player/LivePlayerBufferView;->c()V

    .line 41
    .line 42
    .line 43
    return-void
.end method

.method public final f(I)V
    .locals 2

    .line 1
    sget v0, Lcom/live/R$id;->mTextChannelNo:I

    .line 2
    .line 3
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 4
    .line 5
    .line 6
    move-result-object v1

    .line 7
    check-cast v1, Landroid/widget/TextView;

    .line 8
    .line 9
    invoke-static {p1}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    .line 10
    .line 11
    .line 12
    move-result-object p1

    .line 13
    invoke-virtual {v1, p1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 14
    .line 15
    .line 16
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 17
    .line 18
    .line 19
    move-result-object p1

    .line 20
    check-cast p1, Landroid/widget/TextView;

    .line 21
    .line 22
    const/4 v0, 0x0

    .line 23
    invoke-virtual {p1, v0}, Landroid/view/View;->setVisibility(I)V

    .line 24
    .line 25
    .line 26
    return-void
.end method

.method public final g(Z)V
    .locals 3

    .line 1
    const/4 v0, 0x0

    .line 2
    if-eqz p1, :cond_0

    .line 3
    .line 4
    const/4 p1, 0x0

    .line 5
    goto :goto_0

    .line 6
    :cond_0
    const/16 p1, 0x8

    .line 7
    .line 8
    :goto_0
    sget v1, Lcom/live/R$id;->mBufferView:I

    .line 9
    .line 10
    invoke-virtual {p0, v1}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 11
    .line 12
    .line 13
    move-result-object v2

    .line 14
    check-cast v2, Lcom/live/view/player/LivePlayerBufferView;

    .line 15
    .line 16
    if-eqz v2, :cond_1

    .line 17
    .line 18
    invoke-virtual {v2}, Landroid/view/View;->getVisibility()I

    .line 19
    .line 20
    .line 21
    move-result v2

    .line 22
    if-ne p1, v2, :cond_1

    .line 23
    .line 24
    const/4 v0, 0x1

    .line 25
    :cond_1
    if-nez v0, :cond_2

    .line 26
    .line 27
    invoke-virtual {p0, v1}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 28
    .line 29
    .line 30
    move-result-object v0

    .line 31
    check-cast v0, Lcom/live/view/player/LivePlayerBufferView;

    .line 32
    .line 33
    invoke-virtual {v0, p1}, Lcom/live/view/player/LivePlayerBufferView;->setVisibility(I)V

    .line 34
    .line 35
    .line 36
    :cond_2
    return-void
.end method

.method public final getMActivity()Lz9/a;
    .locals 1

    .line 1
    iget-object v0, p0, Lcom/live/view/player/LivePlayerController;->a:Lz9/a;

    .line 2
    .line 3
    return-object v0
.end method

.method public final h()V
    .locals 1

    .line 1
    sget v0, Lcom/live/R$id;->mNoticeView:I

    .line 2
    .line 3
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 4
    .line 5
    .line 6
    move-result-object v0

    .line 7
    check-cast v0, Lcom/module/view/notice/NoticeTextView;

    .line 8
    .line 9
    if-eqz v0, :cond_0

    .line 10
    .line 11
    invoke-virtual {v0}, Lcom/module/view/notice/NoticeTextView;->m()V

    .line 12
    .line 13
    .line 14
    :cond_0
    return-void
.end method

.method public final setChannelName(Ljava/lang/String;)V
    .locals 1

    .line 1
    const-string v0, "channelName"

    .line 2
    .line 3
    invoke-static {p1, v0}, Lne/k;->f(Ljava/lang/Object;Ljava/lang/String;)V

    .line 4
    .line 5
    .line 6
    sget v0, Lcom/live/R$id;->mNoticeView:I

    .line 7
    .line 8
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 9
    .line 10
    .line 11
    move-result-object v0

    .line 12
    check-cast v0, Lcom/module/view/notice/NoticeTextView;

    .line 13
    .line 14
    if-eqz v0, :cond_0

    .line 15
    .line 16
    invoke-virtual {v0, p1}, Lcom/module/view/notice/NoticeTextView;->setChannelNotice(Ljava/lang/String;)V

    .line 17
    .line 18
    .line 19
    :cond_0
    return-void
.end method

.method public final setMActivity(Lz9/a;)V
    .locals 1

    .line 1
    const-string v0, "<set-?>"

    .line 2
    .line 3
    invoke-static {p1, v0}, Lne/k;->f(Ljava/lang/Object;Ljava/lang/String;)V

    .line 4
    .line 5
    .line 6
    iput-object p1, p0, Lcom/live/view/player/LivePlayerController;->a:Lz9/a;

    .line 7
    .line 8
    return-void
.end method

.method public final setPlayNotice(Ljava/lang/String;)V
    .locals 2

    .line 1
    const-string v0, "text"

    .line 2
    .line 3
    invoke-static {p1, v0}, Lne/k;->f(Ljava/lang/Object;Ljava/lang/String;)V

    .line 4
    .line 5
    .line 6
    invoke-static {p1}, Landroid/text/TextUtils;->isEmpty(Ljava/lang/CharSequence;)Z

    .line 7
    .line 8
    .line 9
    move-result v0

    .line 10
    if-eqz v0, :cond_0

    .line 11
    .line 12
    sget v0, Lcom/live/R$id;->mTvPlayNotice:I

    .line 13
    .line 14
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 15
    .line 16
    .line 17
    move-result-object v0

    .line 18
    check-cast v0, Landroid/widget/TextView;

    .line 19
    .line 20
    const/16 v1, 0x8

    .line 21
    .line 22
    invoke-virtual {v0, v1}, Landroid/view/View;->setVisibility(I)V

    .line 23
    .line 24
    .line 25
    goto :goto_0

    .line 26
    :cond_0
    sget v0, Lcom/live/R$id;->mTvPlayNotice:I

    .line 27
    .line 28
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 29
    .line 30
    .line 31
    move-result-object v0

    .line 32
    check-cast v0, Landroid/widget/TextView;

    .line 33
    .line 34
    const/4 v1, 0x0

    .line 35
    invoke-virtual {v0, v1}, Landroid/view/View;->setVisibility(I)V

    .line 36
    .line 37
    .line 38
    :goto_0
    sget v0, Lcom/live/R$id;->mTvPlayNotice:I

    .line 39
    .line 40
    invoke-virtual {p0, v0}, Lcom/live/view/player/LivePlayerController;->b(I)Landroid/view/View;

    .line 41
    .line 42
    .line 43
    move-result-object v0

    .line 44
    check-cast v0, Landroid/widget/TextView;

    .line 45
    .line 46
    invoke-virtual {v0, p1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    .line 47
    .line 48
    .line 49
    return-void
.end method
