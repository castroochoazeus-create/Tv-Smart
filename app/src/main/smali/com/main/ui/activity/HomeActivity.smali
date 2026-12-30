.class public final Lcom/main/ui/activity/HomeActivity;
.super Lcom/module/basemvp/a;
.source "SourceFile"

# interfaces
.implements Lv8/a;
.implements Lr9/c;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Lcom/module/basemvp/a;",
        "Lv8/a;",
        "Lr9/c;"
    }
.end annotation


# instance fields
.field private E:Z

.field private final F:I

.field private final G:Lbe/h;

.field private final H:Ljava/lang/String;

.field private I:Lx9/x;

.field private J:Lu8/h;

.field private K:Ljava/util/ArrayList;

.field private L:Ljava/util/ArrayList;

.field private M:I

.field private N:Ljc/a;

.field private O:Ll8/t;

.field private V:Lcom/request/result/GetAuthInfoResultData;

.field private final W:Lbe/h;

.field private final X:Lbe/h;

.field private Y:Ljava/util/List;

.field private Z:Lha/m;

.field private g0:Z

.field private h0:Z

.field private i0:Lha/i;

.field private j0:Lha/v;

.field private final k0:Lbe/h;

.field private l0:Z

.field private m0:I

.field private n0:I

.field private final o0:Lbe/h;

.field private final p0:Lbe/h;

.field private final q0:Lcom/main/ui/activity/HomeActivity$p;

.field private final r0:Lcom/main/ui/activity/HomeActivity$o;

.field private final s0:Lbe/h;

.field private t0:Lcom/main/ui/activity/HomeActivity$h;

.field public u0:Ljava/util/Map;


# direct methods
.method public constructor <init>()V
    .locals 1

    .line 1
    new-instance v0, Ljava/util/LinkedHashMap;

    .line 2
    .line 3
    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    .line 4
    .line 5
    .line 6
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->u0:Ljava/util/Map;

    .line 7
    .line 8
    invoke-direct {p0}, Lcom/module/basemvp/a;-><init>()V

    .line 9
    .line 10
    .line 11
    new-instance v0, Lcom/main/ui/activity/HomeActivity$q;

    .line 12
    .line 13
    invoke-direct {v0, p0}, Lcom/main/ui/activity/HomeActivity$q;-><init>(Lcom/main/ui/activity/HomeActivity;)V

    .line 14
    .line 15
    .line 16
    invoke-static {v0}, Lbe/i;->b(Lme/a;)Lbe/h;

    .line 17
    .line 18
    .line 19
    move-result-object v0

    .line 20
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->G:Lbe/h;

    .line 21
    .line 22
    const-string v0, "HomeActivity"

    .line 23
    .line 24
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->H:Ljava/lang/String;

    .line 25
    .line 26
    new-instance v0, Ljava/util/ArrayList;

    .line 27
    .line 28
    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 29
    .line 30
    .line 31
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->K:Ljava/util/ArrayList;

    .line 32
    .line 33
    new-instance v0, Ljava/util/ArrayList;

    .line 34
    .line 35
    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 36
    .line 37
    .line 38
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->L:Ljava/util/ArrayList;

    .line 39
    .line 40
    new-instance v0, Ll8/t;

    .line 41
    .line 42
    invoke-direct {v0}, Ll8/t;-><init>()V

    .line 43
    .line 44
    .line 45
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->O:Ll8/t;

    .line 46
    .line 47
    sget-object v0, Lcom/main/ui/activity/HomeActivity$b;->a:Lcom/main/ui/activity/HomeActivity$b;

    .line 48
    .line 49
    invoke-static {v0}, Lbe/i;->b(Lme/a;)Lbe/h;

    .line 50
    .line 51
    .line 52
    move-result-object v0

    .line 53
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->W:Lbe/h;

    .line 54
    .line 55
    sget-object v0, Lcom/main/ui/activity/HomeActivity$a;->a:Lcom/main/ui/activity/HomeActivity$a;

    .line 56
    .line 57
    invoke-static {v0}, Lbe/i;->b(Lme/a;)Lbe/h;

    .line 58
    .line 59
    .line 60
    move-result-object v0

    .line 61
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->X:Lbe/h;

    .line 62
    .line 63
    new-instance v0, Ljava/util/ArrayList;

    .line 64
    .line 65
    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    .line 66
    .line 67
    .line 68
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->Y:Ljava/util/List;

    .line 69
    .line 70
    sget-object v0, Lcom/main/ui/activity/HomeActivity$m;->a:Lcom/main/ui/activity/HomeActivity$m;

    .line 71
    .line 72
    invoke-static {v0}, Lbe/i;->b(Lme/a;)Lbe/h;

    .line 73
    .line 74
    .line 75
    move-result-object v0

    .line 76
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->k0:Lbe/h;

    .line 77
    .line 78
    const/4 v0, 0x1

    .line 79
    iput v0, p0, Lcom/main/ui/activity/HomeActivity;->m0:I

    .line 80
    .line 81
    new-instance v0, Lcom/main/ui/activity/HomeActivity$e;

    .line 82
    .line 83
    invoke-direct {v0, p0}, Lcom/main/ui/activity/HomeActivity$e;-><init>(Lcom/main/ui/activity/HomeActivity;)V

    .line 84
    .line 85
    .line 86
    invoke-static {v0}, Lbe/i;->b(Lme/a;)Lbe/h;

    .line 87
    .line 88
    .line 89
    move-result-object v0

    .line 90
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->o0:Lbe/h;

    .line 91
    .line 92
    new-instance v0, Lcom/main/ui/activity/HomeActivity$d;

    .line 93
    .line 94
    invoke-direct {v0, p0}, Lcom/main/ui/activity/HomeActivity$d;-><init>(Lcom/main/ui/activity/HomeActivity;)V

    .line 95
    .line 96
    .line 97
    invoke-static {v0}, Lbe/i;->b(Lme/a;)Lbe/h;

    .line 98
    .line 99
    .line 100
    move-result-object v0

    .line 101
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->p0:Lbe/h;

    .line 102
    .line 103
    new-instance v0, Lcom/main/ui/activity/HomeActivity$p;

    .line 104
    .line 105
    invoke-direct {v0, p0}, Lcom/main/ui/activity/HomeActivity$p;-><init>(Lcom/main/ui/activity/HomeActivity;)V

    .line 106
    .line 107
    .line 108
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->q0:Lcom/main/ui/activity/HomeActivity$p;

    .line 109
    .line 110
    new-instance v0, Lcom/main/ui/activity/HomeActivity$o;

    .line 111
    .line 112
    invoke-direct {v0, p0}, Lcom/main/ui/activity/HomeActivity$o;-><init>(Lcom/main/ui/activity/HomeActivity;)V

    .line 113
    .line 114
    .line 115
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->r0:Lcom/main/ui/activity/HomeActivity$o;

    .line 116
    .line 117
    new-instance v0, Lcom/main/ui/activity/HomeActivity$n;

    .line 118
    .line 119
    invoke-direct {v0, p0}, Lcom/main/ui/activity/HomeActivity$n;-><init>(Lcom/main/ui/activity/HomeActivity;)V

    .line 120
    .line 121
    .line 122
    invoke-static {v0}, Lbe/i;->b(Lme/a;)Lbe/h;

    .line 123
    .line 124
    .line 125
    move-result-object v0

    .line 126
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->s0:Lbe/h;

    .line 127
    .line 128
    new-instance v0, Lcom/main/ui/activity/HomeActivity$h;

    .line 129
    .line 130
    invoke-direct {v0, p0}, Lcom/main/ui/activity/HomeActivity$h;-><init>(Lcom/main/ui/activity/HomeActivity;)V

    .line 131
    .line 132
    .line 133
    iput-object v0, p0, Lcom/main/ui/activity/HomeActivity;->t0:Lcom/main/ui/activity/HomeActivity$h;

    .line 134
    .line 135
    return-void
.end method

.method public static final synthetic A6(Lcom/main/ui/activity/HomeActivity;)Lu8/h;
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x68

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lu8/h;

    return-object v0
.end method

.method public static final synthetic B6(Lcom/main/ui/activity/HomeActivity;)I
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x69

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmInt(I[Ljava/lang/Object;)I

    move-result v0

    return v0
.end method

.method public static final synthetic C6(Lcom/main/ui/activity/HomeActivity;)Lx9/x;
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x6a

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lx9/x;

    return-object v0
.end method

.method public static final synthetic D6(Lcom/main/ui/activity/HomeActivity;)Ljava/util/ArrayList;
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x6b

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/ArrayList;

    return-object v0
.end method

.method public static final synthetic E6(Lcom/main/ui/activity/HomeActivity;Z)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x6c

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static final synthetic F6(Lcom/main/ui/activity/HomeActivity;I)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x6d

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static final synthetic G6(Lcom/main/ui/activity/HomeActivity;Lcom/module/event/ShowErrorMsgEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x6e

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static final synthetic H6(Lcom/main/ui/activity/HomeActivity;ZZ)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x6f

    const/4 v1, 0x3

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    const/4 v2, 0x2

    invoke-static/range {p2 .. p2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static final synthetic I6(Lcom/main/ui/activity/HomeActivity;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x70

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final J6(Z)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x71

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final K6(Landroid/view/View;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x72

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private static final L6(Ldb/l;Lcom/main/ui/activity/HomeActivity;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x73

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final M6()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x74

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final N6()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x75

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final P6()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x76

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private static final Q6(Lcom/main/ui/activity/HomeActivity;Lf5/i;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x77

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final R6(I)Z
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x78

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmBoolean(I[Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method private final S6()I
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x79

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmInt(I[Ljava/lang/Object;)I

    move-result v0

    return v0
.end method

.method private final T6()I
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x7a

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmInt(I[Ljava/lang/Object;)I

    move-result v0

    return v0
.end method

.method private final V6()Ljava/util/ArrayList;
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x7b

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/ArrayList;

    return-object v0
.end method

.method private static final X6()Ljava/lang/Integer;
    .locals 2
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x7c

    const/4 v1, 0x0

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/Integer;

    return-object v0
.end method

.method private static final Y6(Lme/l;Ljava/lang/Object;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x7d

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private static final Z6(Lme/l;Ljava/lang/Object;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x7e

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final a7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x7f

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final b7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x80

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final c7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x81

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private static final d7(Lcom/main/ui/activity/HomeActivity;Landroid/view/KeyEvent;)Z
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x82

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmBoolean(I[Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method public static synthetic e6(Lcom/main/ui/activity/HomeActivity;Lf5/i;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x83

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final e7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x84

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private static final f7(Lcom/main/ui/activity/HomeActivity;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x85

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static synthetic g6(Lcom/main/ui/activity/HomeActivity;Landroid/view/KeyEvent;)Z
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x86

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmBoolean(I[Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method private final g7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x87

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static synthetic h6(Lcom/main/ui/activity/HomeActivity;)Z
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x88

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmBoolean(I[Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method private final h7(Ljava/lang/String;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x89

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static synthetic i6(Lme/l;Ljava/lang/Object;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x8a

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private static final i7(Lcom/main/ui/activity/HomeActivity;)Z
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x8b

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmBoolean(I[Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method public static synthetic j6()V
    .locals 2
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x8c

    const/4 v1, 0x0

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final j7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x8d

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private static final k7()V
    .locals 2
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x8e

    const/4 v1, 0x0

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static synthetic l6()Ljava/lang/Integer;
    .locals 2
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x8f

    const/4 v1, 0x0

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/Integer;

    return-object v0
.end method

.method private final l7(Z)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x90

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final n7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x91

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final o7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x92

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static synthetic p6(Lcom/main/ui/activity/HomeActivity;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x93

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final p7(Lcom/module/event/ShowErrorMsgEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x94

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static synthetic q6(Ldb/l;Lcom/main/ui/activity/HomeActivity;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x95

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final q7(ZZ)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x96

    const/4 v1, 0x3

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    const/4 v2, 0x2

    invoke-static/range {p2 .. p2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static synthetic r6(Lcom/main/ui/activity/HomeActivity;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x97

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method static synthetic r7(Lcom/main/ui/activity/HomeActivity;ZZILjava/lang/Object;)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x98

    const/4 v1, 0x5

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    const/4 v2, 0x2

    invoke-static/range {p2 .. p2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    const/4 v2, 0x3

    invoke-static/range {p3 .. p3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    aput-object v3, v1, v2

    const/4 v2, 0x4

    aput-object p4, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static synthetic s6(Lme/l;Ljava/lang/Object;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x99

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final s7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x9a

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final t7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x9b

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final u7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x9c

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private final v7()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x9d

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static final synthetic w6(Lcom/main/ui/activity/HomeActivity;Z)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x9e

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method private static final w7(Lcom/main/ui/activity/HomeActivity;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0x9f

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static final synthetic x6(Lcom/main/ui/activity/HomeActivity;Landroid/view/View;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa0

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public static final synthetic y6(Lcom/main/ui/activity/HomeActivity;)Lha/v;
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa1

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lha/v;

    return-object v0
.end method

.method public static final synthetic z6(Lcom/main/ui/activity/HomeActivity;)Ll8/t;
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa2

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ll8/t;

    return-object v0
.end method


# virtual methods
.method public A1()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa3

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method protected A5()Z
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa4

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmBoolean(I[Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method public B(Ljava/lang/String;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa5

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public G3()I
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa6

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmInt(I[Ljava/lang/Object;)I

    move-result v0

    return v0
.end method

.method public O0()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa7

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final O6(Z)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa8

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public R()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xa9

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public R1()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xaa

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public U()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xab

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final U6()Lwd/k;
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xac

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lwd/k;

    return-object v0
.end method

.method public W1(Lcom/advertlib/bean/AdInfo;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xad

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public W6()Lx8/p;
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xae

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lx8/p;

    return-object v0
.end method

.method public final adLoadCompleteMessage(Lcom/module/event/AdLoadCompleteEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
    .end annotation

    const/16 v0, 0xaf

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public d0(Lcom/request/result/GetAuthInfoResult;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xb0

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public d2(Ljava/util/List;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xb1

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public dispatchKeyEvent(Landroid/view/KeyEvent;)Z
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xb2

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmBoolean(I[Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method public e()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xb3

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public f1(JJ)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xb4

    const/4 v1, 0x3

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p2}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    aput-object v3, v1, v2

    const/4 v2, 0x2

    invoke-static/range {p3 .. p4}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public f3(Lcom/advertlib/bean/AdInfo;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xb5

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method protected g5()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xb6

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final handleExchangeSuccess(Lg2/b;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
    .end annotation

    const/16 v0, 0xb7

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final handleMessageUpdateEvent(Lcom/module/event/MsgUnReadSizeUpdateEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
        threadMode = .enum Lorg/greenrobot/eventbus/ThreadMode;->MAIN:Lorg/greenrobot/eventbus/ThreadMode;
    .end annotation

    const/16 v0, 0xb8

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public k3()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xb9

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public l(Ljava/util/List;Ljava/lang/String;Z)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xba

    const/4 v1, 0x4

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    const/4 v2, 0x2

    aput-object p2, v1, v2

    const/4 v2, 0x3

    invoke-static/range {p3 .. p3}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public m0(Ljava/lang/String;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xbb

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final m7(Z)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xbc

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public o0()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xbd

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public onBackPressed()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xbe

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method protected onCreate(Landroid/os/Bundle;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xbf

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method protected onDestroy()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xc0

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final onEventShowErrorMsg(Lcom/module/event/ShowErrorMsgEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
        sticky = true
        threadMode = .enum Lorg/greenrobot/eventbus/ThreadMode;->MAIN:Lorg/greenrobot/eventbus/ThreadMode;
    .end annotation

    const/16 v0, 0xc1

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final onEventTimeChanged(Lcom/module/event/TimeChangedEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
        threadMode = .enum Lorg/greenrobot/eventbus/ThreadMode;->MAIN:Lorg/greenrobot/eventbus/ThreadMode;
    .end annotation

    const/16 v0, 0xc2

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final onEventUsbChanged(Lcom/module/event/UsbChangedEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
        threadMode = .enum Lorg/greenrobot/eventbus/ThreadMode;->MAIN:Lorg/greenrobot/eventbus/ThreadMode;
    .end annotation

    const/16 v0, 0xc3

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public onKeyDown(ILandroid/view/KeyEvent;)Z
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xc4

    const/4 v1, 0x3

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    aput-object v3, v1, v2

    const/4 v2, 0x2

    aput-object p2, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmBoolean(I[Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method public onKeyUp(ILandroid/view/KeyEvent;)Z
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xc5

    const/4 v1, 0x3

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    aput-object v3, v1, v2

    const/4 v2, 0x2

    aput-object p2, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmBoolean(I[Ljava/lang/Object;)Z

    move-result v0

    return v0
.end method

.method protected onRestart()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xc6

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method protected onResume()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xc7

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method protected onStop()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xc8

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public onSuccess()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xc9

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final playSearchLiveChannel(Lcom/module/event/PlayVoiceSearchLiveEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
        threadMode = .enum Lorg/greenrobot/eventbus/ThreadMode;->MAIN:Lorg/greenrobot/eventbus/ThreadMode;
    .end annotation

    const/16 v0, 0xca

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final refreshTableMessage(Lcom/module/event/RefreshTableTitleEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
        sticky = true
        threadMode = .enum Lorg/greenrobot/eventbus/ThreadMode;->MAIN:Lorg/greenrobot/eventbus/ThreadMode;
    .end annotation

    const/16 v0, 0xcb

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final refreshUerInfoDisplayMessage(Lcom/module/event/RefreshUerInfoDisplayEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
    .end annotation

    const/16 v0, 0xcc

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public bridge synthetic s5()Lca/a;
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xcd

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lca/a;

    return-object v0
.end method

.method public final showJoinMembershipMessage(Lcom/module/event/ShowJoinMembershipEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
    .end annotation

    const/16 v0, 0xce

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public t5(Lcom/module/event/AwakenVoiceAssistEvent;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xcf

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public t6(I)Landroid/view/View;
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xd0

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmObject(I[Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/view/View;

    return-object v0
.end method

.method public u0(Ljava/lang/Exception;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xd1

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public final updateCouponReceiveStatus(Lcom/module/event/UpdateCouponReceiveStatus;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    .annotation runtime Lye/m;
    .end annotation

    const/16 v0, 0xd2

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public v(Z)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xd3

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public y0()V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xd4

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public y2(I)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xd5

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public z(Ljava/lang/String;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xd6

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public z0(Ljava/lang/String;Ljava/util/List;)V
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xd7

    const/4 v1, 0x3

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    aput-object p1, v1, v2

    const/4 v2, 0x2

    aput-object p2, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method public z2(I)V
    .locals 4
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xd8

    const/4 v1, 0x2

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    const/4 v2, 0x1

    invoke-static/range {p1 .. p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    aput-object v3, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmVoid(I[Ljava/lang/Object;)V

    return-void
.end method

.method protected z5()I
    .locals 3
    .annotation build LVMP_Protected;
    .end annotation

    const/16 v0, 0xd9

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/Object;

    const/4 v2, 0x0

    aput-object p0, v1, v2

    invoke-static {v0, v1}, LEpic/VProtect;->VmInt(I[Ljava/lang/Object;)I

    move-result v0

    return v0
.end method
