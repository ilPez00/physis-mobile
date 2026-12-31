package xyz.physis.mobile.ui.screens;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u0000>\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010 \n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0000\u001a4\u0010\u0000\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0004\u001a\u00020\u00052\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00010\u00072\f\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00010\u0007H\u0003\u001aL\u0010\t\u001a\u00020\u00012\f\u0010\n\u001a\b\u0012\u0004\u0012\u00020\u00030\u000b2\f\u0010\f\u001a\b\u0012\u0004\u0012\u00020\r0\u000b2\u0012\u0010\u000e\u001a\u000e\u0012\u0004\u0012\u00020\u0003\u0012\u0004\u0012\u00020\u00010\u000f2\u0012\u0010\u0010\u001a\u000e\u0012\u0004\u0012\u00020\u0003\u0012\u0004\u0012\u00020\u00010\u000fH\u0003\u001a\u0010\u0010\u0011\u001a\u00020\u00012\u0006\u0010\u0012\u001a\u00020\u0013H\u0007\u001a\u001a\u0010\u0014\u001a\u00020\u00012\u0006\u0010\u0015\u001a\u00020\r2\b\u0010\u0002\u001a\u0004\u0018\u00010\u0003H\u0003\u001a&\u0010\u0016\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u00032\u0006\u0010\u0012\u001a\u00020\u00132\f\u0010\u0017\u001a\b\u0012\u0004\u0012\u00020\u00010\u0007H\u0003\u001a\u0010\u0010\u0018\u001a\u00020\u00012\u0006\u0010\u0019\u001a\u00020\u001aH\u0003\u00a8\u0006\u001b"}, d2 = {"AgentCard", "", "agent", "Lxyz/physis/mobile/model/AgentDef;", "sessionCount", "", "onOpen", "Lkotlin/Function0;", "onNew", "AgentList", "agents", "", "conversations", "Lxyz/physis/mobile/model/Conversation;", "onAgentSelected", "Lkotlin/Function1;", "onNewConversation", "AgentsScreen", "vm", "Lxyz/physis/mobile/MainViewModel;", "ConversationRow", "conv", "ConversationView", "onBack", "MessageBubble", "msg", "Lxyz/physis/mobile/model/Message;", "app_debug"})
public final class AgentsScreenKt {
    
    @androidx.compose.runtime.Composable()
    public static final void AgentsScreen(@org.jetbrains.annotations.NotNull()
    xyz.physis.mobile.MainViewModel vm) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void AgentList(java.util.List<xyz.physis.mobile.model.AgentDef> agents, java.util.List<xyz.physis.mobile.model.Conversation> conversations, kotlin.jvm.functions.Function1<? super xyz.physis.mobile.model.AgentDef, kotlin.Unit> onAgentSelected, kotlin.jvm.functions.Function1<? super xyz.physis.mobile.model.AgentDef, kotlin.Unit> onNewConversation) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void AgentCard(xyz.physis.mobile.model.AgentDef agent, int sessionCount, kotlin.jvm.functions.Function0<kotlin.Unit> onOpen, kotlin.jvm.functions.Function0<kotlin.Unit> onNew) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void ConversationRow(xyz.physis.mobile.model.Conversation conv, xyz.physis.mobile.model.AgentDef agent) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void ConversationView(xyz.physis.mobile.model.AgentDef agent, xyz.physis.mobile.MainViewModel vm, kotlin.jvm.functions.Function0<kotlin.Unit> onBack) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void MessageBubble(xyz.physis.mobile.model.Message msg) {
    }
}