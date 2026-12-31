package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.AgentDef
import xyz.physis.mobile.model.BUILT_IN_AGENTS
import xyz.physis.mobile.model.Conversation
import xyz.physis.mobile.model.Message
import xyz.physis.mobile.ui.theme.*
import java.util.UUID

@Composable
fun AgentsScreen(vm: MainViewModel) {
    var selectedAgent by remember { mutableStateOf<AgentDef?>(null) }
    val conversations by vm.conversations.collectAsState(initial = emptyList())

    if (selectedAgent != null) {
        ConversationView(
            agent = selectedAgent!!,
            vm = vm,
            onBack = { selectedAgent = null }
        )
    } else {
        AgentList(
            agents = BUILT_IN_AGENTS,
            conversations = conversations,
            onAgentSelected = { selectedAgent = it },
            onNewConversation = { agent ->
                vm.newConversation(agent)
                selectedAgent = agent
            }
        )
    }
}

@Composable
private fun AgentList(
    agents: List<AgentDef>,
    conversations: List<Conversation>,
    onAgentSelected: (AgentDef) -> Unit,
    onNewConversation: (AgentDef) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PhysisNearBlack)
            .statusBarsPadding()
    ) {
        Text(
            text = "Agents",
            color = PhysisGold,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(agents) { agent ->
                AgentCard(
                    agent = agent,
                    sessionCount = conversations.count { it.agentId == agent.id },
                    onOpen = { onAgentSelected(agent) },
                    onNew = { onNewConversation(agent) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = PhysisOutline)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Recent sessions",
                    color = PhysisTextDim,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (conversations.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "No sessions yet",
                        subtitle = "Start a conversation with any agent above"
                    )
                }
            } else {
                items(conversations.take(10)) { conv ->
                    val agent = agents.find { it.id == conv.agentId }
                    ConversationRow(conv, agent)
                }
            }
        }
    }
}

@Composable
private fun AgentCard(
    agent: AgentDef,
    sessionCount: Int,
    onOpen: () -> Unit,
    onNew: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = agent.available, onClick = onOpen),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (agent.available) PhysisSurface else PhysisSurface.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = agent.icon, fontSize = 28.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = agent.name,
                    color = if (agent.available) PhysisText else PhysisTextDim,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = agent.description,
                    color = PhysisTextDim,
                    fontSize = 12.sp
                )
                if (sessionCount > 0) {
                    Text(
                        text = "$sessionCount session${if (sessionCount != 1) "s" else ""}",
                        color = PhysisViolet,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (agent.available) {
                OutlinedButton(
                    onClick = onNew,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PhysisGold),
                    border = BorderStroke(1.dp, PhysisOutline)
                ) {
                    Text("+ New", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(conv: Conversation, agent: AgentDef?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = agent?.icon ?: "💬", fontSize = 18.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = conv.title, color = PhysisText, fontSize = 13.sp)
            Text(text = formatTimestamp(conv.updatedAt), color = PhysisTextDim, fontSize = 11.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null,
            tint = PhysisOutline, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ConversationView(
    agent: AgentDef,
    vm: MainViewModel,
    onBack: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val messages by vm.currentMessages.collectAsState(initial = emptyList())
    val isThinking by vm.isThinking.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PhysisNearBlack)
            .statusBarsPadding()
    ) {
        // ── Top bar ────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PhysisText)
            }
            Text(text = agent.icon, fontSize = 20.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = agent.name, color = PhysisText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(text = agent.description, color = PhysisTextDim, fontSize = 11.sp)
            }
            if (isThinking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = PhysisViolet,
                    strokeWidth = 2.dp
                )
            }
        }

        HorizontalDivider(color = PhysisOutline)

        // ── Messages ───────────────────────────────────────────────────────
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "Start a conversation",
                        subtitle = "Ask ${agent.name} anything"
                    )
                }
            }
            items(messages, key = { it.id }) { msg ->
                MessageBubble(msg)
            }
        }

        // ── Input ──────────────────────────────────────────────────────────
        HorizontalDivider(color = PhysisOutline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .imePadding(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message ${agent.name}…", color = PhysisTextDim) },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = PhysisText,
                    unfocusedTextColor = PhysisText,
                    cursorColor = PhysisViolet,
                    focusedBorderColor = PhysisViolet,
                    unfocusedBorderColor = PhysisOutline,
                    focusedContainerColor = PhysisSurface,
                    unfocusedContainerColor = PhysisSurface,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (input.isNotBlank() && !isThinking) {
                        vm.sendMessage(input, agent)
                        input = ""
                    }
                }),
                maxLines = 4
            )
            FilledIconButton(
                onClick = {
                    if (input.isNotBlank() && !isThinking) {
                        vm.sendMessage(input, agent)
                        input = ""
                    }
                },
                enabled = input.isNotBlank() && !isThinking,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = PhysisViolet,
                    contentColor = PhysisText
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: Message) {
    val isUser = msg.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier.widthIn(max = 300.dp),
            shape = RoundedCornerShape(
                topStart = if (isUser) 12.dp else 4.dp,
                topEnd = if (isUser) 4.dp else 12.dp,
                bottomStart = 12.dp,
                bottomEnd = 12.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) PhysisVioletDim else PhysisSurface2
            )
        ) {
            Text(
                text = msg.content,
                color = PhysisText,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
